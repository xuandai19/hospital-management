package vn.hospital.gateway;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.hospital.common.web.Headers;

/** Ghi đè X-User-Role / X-Patient-Id từ JWT; giá trị do client tự gửi luôn bị loại bỏ. */
class IdentityHeaderFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Map<String, String> identity = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken token) {
            put(identity, Headers.USER_ROLE, token.getToken().getClaim("role"));
            put(identity, Headers.PATIENT_ID, token.getToken().getClaim("patientId"));
        }
        chain.doFilter(new IdentityRequest(request, identity), response);
    }

    private static void put(Map<String, String> target, String header, Object value) {
        if (value != null) {
            target.put(header, String.valueOf(value));
        }
    }

    private static final class IdentityRequest extends HttpServletRequestWrapper {
        private final Map<String, String> identity;

        private IdentityRequest(HttpServletRequest request, Map<String, String> identity) {
            super(request);
            this.identity = identity;
        }

        private static boolean managed(String name) {
            return Headers.USER_ROLE.equalsIgnoreCase(name) || Headers.PATIENT_ID.equalsIgnoreCase(name);
        }

        @Override
        public String getHeader(String name) {
            return managed(name) ? identity.get(name) : super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (!managed(name)) {
                return super.getHeaders(name);
            }
            String value = identity.get(name);
            return Collections.enumeration(value == null ? List.<String>of() : List.of(value));
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            List<String> names = new ArrayList<>(Collections.list(super.getHeaderNames()));
            names.removeIf(IdentityRequest::managed);
            names.addAll(identity.keySet());
            return Collections.enumeration(names);
        }
    }
}
