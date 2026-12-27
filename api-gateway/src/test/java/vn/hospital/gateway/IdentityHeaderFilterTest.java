package vn.hospital.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class IdentityHeaderFilterTest {

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private static HttpServletRequest spoofedRequest() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-User-Role")).thenReturn("ADMIN");
        when(request.getHeader("X-Patient-Id")).thenReturn("999");
        when(request.getHeaderNames()).thenReturn(Collections.enumeration(List.of("x-user-role", "x-patient-id")));
        return request;
    }

    private static HttpServletRequest filtered(HttpServletRequest request) throws Exception {
        AtomicReference<HttpServletRequest> seen = new AtomicReference<>();
        new IdentityHeaderFilter().doFilter(request, mock(HttpServletResponse.class),
                (req, res) -> seen.set((HttpServletRequest) req));
        return seen.get();
    }

    @Test
    void stripsSpoofedHeadersWithoutToken() throws Exception {
        HttpServletRequest result = filtered(spoofedRequest());

        assertThat(result.getHeader("X-User-Role")).isNull();
        assertThat(Collections.list(result.getHeaderNames())).isEmpty();
    }

    @Test
    void takesIdentityFromToken() throws Exception {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").claim("role", "PATIENT").claim("patientId", 7).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        HttpServletRequest result = filtered(spoofedRequest());

        assertThat(result.getHeader("X-User-Role")).isEqualTo("PATIENT");
        assertThat(result.getHeader("X-Patient-Id")).isEqualTo("7");
    }
}
