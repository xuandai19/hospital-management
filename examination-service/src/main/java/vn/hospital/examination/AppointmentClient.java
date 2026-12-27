package vn.hospital.examination;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import vn.hospital.common.error.BusinessException;
import vn.hospital.common.web.CorrelationPropagationInterceptor;

@Component
public class AppointmentClient {
    private final RestClient http;

    public AppointmentClient(RestClient.Builder builder, @Value("${hospital.clients.appointment-url}") String url,
            @Value("${hospital.clients.read-timeout:2s}") Duration readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(1));
        factory.setReadTimeout(readTimeout);
        this.http = builder.clone().baseUrl(url).requestFactory(factory)
                .requestInterceptor(new CorrelationPropagationInterceptor()).build();
    }

    public record AppointmentInfo(Long id, Long patientId, Long doctorId, String status) {
    }

    @Retry(name = "appointmentService")
    @CircuitBreaker(name = "appointmentService")
    public AppointmentInfo get(long id) {
        try {
            return http.get().uri("/internal/appointments/{id}", id).retrieve().body(AppointmentInfo.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw BusinessException.notFound("Không tìm thấy lịch hẹn id=" + id);
        }
    }
}
