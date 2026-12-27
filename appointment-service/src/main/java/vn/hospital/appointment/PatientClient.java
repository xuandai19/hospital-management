package vn.hospital.appointment;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Component
public class PatientClient {
    private final RestClient http;

    public PatientClient(RestClient.Builder builder, @Value("${hospital.clients.patient-url}") String url,
            @Value("${hospital.clients.read-timeout:2s}") Duration readTimeout) {
        this.http = RestClients.create(builder, url, readTimeout);
    }

    @Retry(name = "patientService")
    @CircuitBreaker(name = "patientService")
    public boolean exists(long patientId) {
        try {
            http.get().uri("/api/patients/{id}", patientId).retrieve().toBodilessEntity();
            return true;
        } catch (HttpClientErrorException.NotFound e) {
            return false;
        }
    }
}
