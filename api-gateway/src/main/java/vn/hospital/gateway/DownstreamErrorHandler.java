package vn.hospital.gateway;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import vn.hospital.common.error.ApiError;

/** Service phía sau không phản hồi -> 503 có correlationId thay vì 500 chung chung. */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class DownstreamErrorHandler {
    private static final Logger log = LoggerFactory.getLogger(DownstreamErrorHandler.class);

    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<ApiError> unreachable(ResourceAccessException ex) {
        log.error("Downstream service unreachable: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiError.of(503, "SERVICE_UNAVAILABLE", "Dịch vụ tạm thời không sẵn sàng", List.of()));
    }
}
