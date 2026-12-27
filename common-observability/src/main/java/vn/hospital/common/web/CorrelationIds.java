package vn.hospital.common.web;

import java.util.UUID;
import java.util.regex.Pattern;

public final class CorrelationIds {
    private static final Pattern SAFE = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    private CorrelationIds() {
    }

    /** Giữ nguyên id hợp lệ; id thiếu hoặc có ký tự lạ (nguy cơ log injection) được thay bằng UUID mới. */
    public static String sanitizeOrNew(String candidate) {
        if (candidate != null && SAFE.matcher(candidate).matches()) {
            return candidate;
        }
        return UUID.randomUUID().toString();
    }
}
