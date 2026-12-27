package vn.hospital.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import vn.hospital.common.web.CorrelationIds;

class CorrelationIdsTest {

    @Test
    void keepsSafeId() {
        assertThat(CorrelationIds.sanitizeOrNew("demo-req-001")).isEqualTo("demo-req-001");
    }

    @Test
    void replacesUnsafeOrMissingId() {
        assertThat(CorrelationIds.sanitizeOrNew("x\nINFO forged")).doesNotContain("forged");
        assertThat(CorrelationIds.sanitizeOrNew(null)).isNotBlank();
        assertThat(CorrelationIds.sanitizeOrNew("a".repeat(65))).hasSize(36);
    }
}
