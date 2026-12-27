package vn.hospital.appointment;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import vn.hospital.common.error.BusinessException;

/** Retry an toàn vì hold/release idempotent theo holderRef. */
@Component
public class DoctorClient {
    private final RestClient http;

    public DoctorClient(RestClient.Builder builder, @Value("${hospital.clients.doctor-url}") String url,
            @Value("${hospital.clients.read-timeout:2s}") Duration readTimeout) {
        this.http = RestClients.create(builder, url, readTimeout);
    }

    @Retry(name = "doctorService")
    @CircuitBreaker(name = "doctorService")
    public SlotInfo hold(long slotId, String holderRef) {
        try {
            return http.post().uri("/internal/slots/{id}/hold", slotId)
                    .body(Map.of("holderRef", holderRef))
                    .retrieve().body(SlotInfo.class);
        } catch (HttpClientErrorException.Conflict e) {
            throw BusinessException.conflict("SLOT_UNAVAILABLE", "Khung giờ đã được đặt hoặc đã qua");
        } catch (HttpClientErrorException.NotFound e) {
            throw BusinessException.notFound("Không tìm thấy khung giờ id=" + slotId);
        }
    }

    @Retry(name = "doctorService")
    @CircuitBreaker(name = "doctorService")
    public void release(long slotId, String holderRef) {
        http.post().uri("/internal/slots/{id}/release", slotId)
                .body(Map.of("holderRef", holderRef))
                .retrieve().toBodilessEntity();
    }
}
