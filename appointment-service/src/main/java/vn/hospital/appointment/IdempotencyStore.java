package vn.hospital.appointment;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Khoá idempotency theo (patientId, Idempotency-Key). Khoá chính trong DB chặn hai request đồng thời. */
@Repository
public class IdempotencyStore {
    private static final Duration STALE_CLAIM = Duration.ofMinutes(2);
    private final JdbcTemplate jdbc;

    public IdempotencyStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Claim(String requestHash, Long appointmentId) {
    }

    /** @return rỗng nếu vừa giành được khoá; ngược lại là bản ghi đã tồn tại. */
    public Optional<Claim> claim(long patientId, String key, String requestHash) {
        // Request trước bị chết giữa chừng thì cho phép giành lại sau một khoảng thời gian.
        jdbc.update("DELETE FROM idempotency_keys WHERE patient_id = ? AND idem_key = ? "
                + "AND appointment_id IS NULL AND created_at < ?",
                patientId, key, Timestamp.from(Instant.now().minus(STALE_CLAIM)));
        int inserted = jdbc.update("INSERT INTO idempotency_keys(patient_id, idem_key, request_hash, created_at) "
                + "VALUES (?, ?, ?, ?) ON CONFLICT DO NOTHING", patientId, key, requestHash, Timestamp.from(Instant.now()));
        if (inserted == 1) {
            return Optional.empty();
        }
        return jdbc.query("SELECT request_hash, appointment_id FROM idempotency_keys WHERE patient_id = ? AND idem_key = ?",
                (rs, i) -> new Claim(rs.getString("request_hash"), rs.getObject("appointment_id", Long.class)),
                patientId, key).stream().findFirst();
    }

    public void complete(long patientId, String key, long appointmentId) {
        jdbc.update("UPDATE idempotency_keys SET appointment_id = ? WHERE patient_id = ? AND idem_key = ?",
                appointmentId, patientId, key);
    }

    public void abandon(long patientId, String key) {
        jdbc.update("DELETE FROM idempotency_keys WHERE patient_id = ? AND idem_key = ? AND appointment_id IS NULL",
                patientId, key);
    }
}
