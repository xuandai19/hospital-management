package vn.hospital.common.error;

import java.time.Instant;
import java.util.List;
import org.slf4j.MDC;
import vn.hospital.common.web.Headers;

public record ApiError(Instant timestamp, int status, String code, String message, String correlationId, List<String> details) {

    public static ApiError of(int status, String code, String message, List<String> details) {
        return new ApiError(Instant.now(), status, code, message, MDC.get(Headers.MDC_CORRELATION_ID), details);
    }
}
