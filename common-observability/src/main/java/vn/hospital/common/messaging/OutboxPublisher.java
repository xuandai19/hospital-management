package vn.hospital.common.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.hospital.common.web.Headers;

/** Transactional Outbox: sự kiện được ghi cùng transaction với dữ liệu nghiệp vụ. */
public class OutboxPublisher {
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    public OutboxPublisher(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(String routingKey, Map<String, Object> data) {
        EventEnvelope event = new EventEnvelope(UUID.randomUUID(), routingKey, Instant.now(),
                MDC.get(Headers.MDC_CORRELATION_ID), data);
        try {
            jdbc.update("INSERT INTO outbox_events(id, routing_key, payload, created_at) VALUES (?, ?, ?, ?)",
                    event.eventId(), routingKey, mapper.writeValueAsString(event), Timestamp.from(event.occurredAt()));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Không serialize được sự kiện " + routingKey, e);
        }
    }
}
