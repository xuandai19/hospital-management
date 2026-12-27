package vn.hospital.common.web;

import java.io.IOException;
import org.slf4j.MDC;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

/** Chuyển tiếp X-Correlation-Id khi service gọi service. */
public class CorrelationPropagationInterceptor implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
        String id = MDC.get(Headers.MDC_CORRELATION_ID);
        if (id != null) {
            request.getHeaders().set(Headers.CORRELATION_ID, id);
        }
        return execution.execute(request, body);
    }
}
