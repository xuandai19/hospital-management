package vn.hospital.common.messaging;

import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Đẩy sự kiện từ outbox sang RabbitMQ (at-least-once). Chỉ đánh dấu đã gửi sau khi broker xác nhận;
 * RabbitMQ ngừng thì sự kiện nằm chờ trong DB.
 */
public class OutboxRelay {
    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final JdbcTemplate jdbc;
    private final RabbitTemplate rabbit;
    private final TransactionTemplate transaction;

    public OutboxRelay(JdbcTemplate jdbc, RabbitTemplate rabbit, TransactionTemplate transaction) {
        this.jdbc = jdbc;
        this.rabbit = rabbit;
        this.transaction = transaction;
    }

    private record Row(UUID id, String routingKey, String payload) {
    }

    @Scheduled(fixedDelayString = "${hospital.outbox.delay-ms:1000}")
    public void relay() {
        try {
            transaction.executeWithoutResult(status -> publishBatch());
        } catch (RuntimeException e) {
            log.warn("Outbox relay failed, will retry: {}", e.getMessage());
        }
    }

    @Scheduled(cron = "0 30 3 * * *")
    public void purge() {
        jdbc.update("DELETE FROM outbox_events WHERE published_at < ?",
                Timestamp.from(Instant.now().minus(Duration.ofDays(7))));
    }

    private void publishBatch() {
        List<Row> rows = jdbc.query("SELECT id, routing_key, payload FROM outbox_events WHERE published_at IS NULL "
                        + "ORDER BY created_at LIMIT 50 FOR UPDATE SKIP LOCKED",
                (rs, i) -> new Row(rs.getObject("id", UUID.class), rs.getString("routing_key"), rs.getString("payload")));
        for (Row row : rows) {
            Message message = MessageBuilder.withBody(row.payload().getBytes(StandardCharsets.UTF_8))
                    .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                    .setMessageId(row.id().toString())
                    .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                    .build();
            rabbit.invoke(operations -> {
                operations.send(Topology.EXCHANGE, row.routingKey(), message);
                operations.waitForConfirmsOrDie(5_000);
                return null;
            });
            jdbc.update("UPDATE outbox_events SET published_at = ? WHERE id = ?", Timestamp.from(Instant.now()), row.id());
            log.info("Published event {} id={}", row.routingKey(), row.id());
        }
    }
}
