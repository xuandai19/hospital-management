package vn.hospital.notification;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.hospital.common.messaging.EventEnvelope;
import vn.hospital.common.messaging.ProcessedEventStore;

class NotificationServiceTest {
    private final NotificationRepository repository = mock(NotificationRepository.class);
    private final ProcessedEventStore processed = mock(ProcessedEventStore.class);
    private final NotificationService service = new NotificationService(repository, processed);

    @Test
    void sendsOnceForRedeliveredEvent() {
        EventEnvelope event = new EventEnvelope(UUID.randomUUID(), "appointment.cancelled", Instant.now(), "c1",
                Map.of("appointmentId", 4, "patientId", 1));
        when(processed.firstTime(any(), any())).thenReturn(true, false);

        service.handle(event);
        service.handle(event);

        verify(repository, times(1)).save(any());
    }
}
