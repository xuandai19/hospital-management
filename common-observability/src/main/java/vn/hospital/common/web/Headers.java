package vn.hospital.common.web;

/** Tên header dùng chung giữa gateway và các service. */
public final class Headers {
    public static final String CORRELATION_ID = "X-Correlation-Id";
    public static final String USER_ROLE = "X-User-Role";
    public static final String PATIENT_ID = "X-Patient-Id";
    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    public static final String MDC_CORRELATION_ID = "correlationId";

    private Headers() {
    }
}
