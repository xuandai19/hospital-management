package vn.hospital.appointment;

import java.time.Duration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import vn.hospital.common.web.CorrelationPropagationInterceptor;

final class RestClients {
    private RestClients() {
    }

    /** Timeout ngắn để một service chậm không kéo sập appointment-service. */
    static RestClient create(RestClient.Builder builder, String baseUrl, Duration readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(1));
        factory.setReadTimeout(readTimeout);
        return builder.clone()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .requestInterceptor(new CorrelationPropagationInterceptor())
                .build();
    }
}
