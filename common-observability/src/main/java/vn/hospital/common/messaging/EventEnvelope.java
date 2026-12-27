package vn.hospital.common.messaging;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Phong bì sự kiện. data chỉ chứa định danh và số liệu cần thiết (data minimization),
 * không chứa chẩn đoán hay thông tin cá nhân.
 */
public record EventEnvelope(UUID eventId, String type, Instant occurredAt, String correlationId, Map<String, Object> data) {

    public long longValue(String key) {
        return ((Number) required(key)).longValue();
    }

    public String text(String key) {
        return String.valueOf(required(key));
    }

    private Object required(String key) {
        Object value = data.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Event " + type + " thiếu trường " + key);
        }
        return value;
    }
}
