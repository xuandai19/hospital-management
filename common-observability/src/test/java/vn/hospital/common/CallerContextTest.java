package vn.hospital.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import vn.hospital.common.error.BusinessException;
import vn.hospital.common.web.CallerContext;
import vn.hospital.common.web.Headers;

class CallerContextTest {

    @AfterEach
    void clear() {
        RequestContextHolder.resetRequestAttributes();
    }

    private static void caller(String role, String patientId) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader(Headers.USER_ROLE)).thenReturn(role);
        when(request.getHeader(Headers.PATIENT_ID)).thenReturn(patientId);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @Test
    void patientSeesOnlyOwnData() {
        caller("PATIENT", "7");
        CallerContext.requirePatientAccess(7);
        assertThat(CallerContext.scopePatientId(null)).isEqualTo(7L);
        assertThatThrownBy(() -> CallerContext.requirePatientAccess(8)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> CallerContext.scopePatientId(8L)).isInstanceOf(BusinessException.class);
    }

    @Test
    void patientTokenWithoutIdIsRejected() {
        caller("PATIENT", null);
        assertThatThrownBy(() -> CallerContext.scopePatientId(null)).isInstanceOf(BusinessException.class);
    }

    @Test
    void staffIsNotRestricted() {
        caller("ADMIN", null);
        CallerContext.requirePatientAccess(8);
        assertThat(CallerContext.scopePatientId(null)).isNull();
    }
}
