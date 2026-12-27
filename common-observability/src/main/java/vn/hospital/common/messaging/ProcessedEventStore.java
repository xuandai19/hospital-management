package vn.hospital.common.messaging;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Idempotent consumer: cùng một eventId chỉ được xử lý một lần cho mỗi consumer. */
public class ProcessedEventStore {
    private final JdbcTemplate jdbc;

    public ProcessedEventStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Gọi trong cùng transaction với xử lý nghiệp vụ; trả về false nếu là bản tin lặp. */
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean firstTime(String consumer, UUID eventId) {
        return jdbc.update("INSERT INTO processed_events(consumer, event_id, processed_at) VALUES (?, ?, ?) "
                + "ON CONFLICT DO NOTHING", consumer, eventId, Timestamp.from(Instant.now())) == 1;
    }
}
