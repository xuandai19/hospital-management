package vn.hospital.common.web;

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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Gắn X-Correlation-Id vào MDC, response và request (để gateway chuyển tiếp xuống service),
 * đồng thời ghi một dòng log cho mỗi request. Không log body/query vì có thể chứa dữ liệu cá nhân.
 */
public class CorrelationIdFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(CorrelationIdFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String id = CorrelationIds.sanitizeOrNew(request.getHeader(Headers.CORRELATION_ID));
        MDC.put(Headers.MDC_CORRELATION_ID, id);
        response.setHeader(Headers.CORRELATION_ID, id);
        long start = System.nanoTime();
        try {
            chain.doFilter(new WithCorrelationId(request, id), response);
        } finally {
            if (!request.getRequestURI().startsWith("/actuator")) {
                log.info("HTTP {} {} -> {} ({} ms)", request.getMethod(), request.getRequestURI(),
                        response.getStatus(), (System.nanoTime() - start) / 1_000_000);
            }
            MDC.remove(Headers.MDC_CORRELATION_ID);
        }
    }

    private static final class WithCorrelationId extends HttpServletRequestWrapper {
        private final String id;

        private WithCorrelationId(HttpServletRequest request, String id) {
            super(request);
            this.id = id;
        }

        @Override
        public String getHeader(String name) {
            return Headers.CORRELATION_ID.equalsIgnoreCase(name) ? id : super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            return Headers.CORRELATION_ID.equalsIgnoreCase(name)
                    ? Collections.enumeration(List.of(id)) : super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            List<String> names = new ArrayList<>(Collections.list(super.getHeaderNames()));
            if (names.stream().noneMatch(Headers.CORRELATION_ID::equalsIgnoreCase)) {
                names.add(Headers.CORRELATION_ID);
            }
            return Collections.enumeration(names);
        }
    }
}
