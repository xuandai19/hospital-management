package vn.hospital.common.error;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Chỉ được nạp ở service có spring-tx (gateway không có DB). */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class DataExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(DataExceptionHandler.class);

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> constraint(DataIntegrityViolationException ex) {
        // Không trả/ghi chi tiết SQL vì có thể chứa dữ liệu cá nhân.
        log.warn("Data constraint violated: {}", ex.getClass().getSimpleName());
        return conflict("DATA_CONFLICT", "Dữ liệu bị trùng hoặc vi phạm ràng buộc");
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ApiError> stale(OptimisticLockingFailureException ex) {
        log.warn("Concurrent modification detected");
        return conflict("CONCURRENT_UPDATE", "Bản ghi vừa được người khác cập nhật, hãy tải lại và thử lại");
    }

    private static ResponseEntity<ApiError> conflict(String code, String message) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiError.of(409, code, message, List.of()));
    }
}
