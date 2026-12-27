package vn.hospital.common.config;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;

/** CHỈ DÙNG ĐỂ DEMO ROLLBACK: giả lập phiên bản lỗi bằng cách báo health DOWN. */
public class FaultInjectionHealthIndicator implements HealthIndicator {

    @Override
    public Health health() {
        return Health.down().withDetail("reason", "hospital.fault-inject=true (demo rollback)").build();
    }
}
