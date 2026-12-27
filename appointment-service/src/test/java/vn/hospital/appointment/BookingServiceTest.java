package vn.hospital.appointment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.ResourceAccessException;
import vn.hospital.appointment.Dtos.BookRequest;
import vn.hospital.common.error.BusinessException;
import vn.hospital.common.messaging.OutboxPublisher;

class BookingServiceTest {
    private final AppointmentRepository repository = mock(AppointmentRepository.class);
    private final IdempotencyStore idempotency = mock(IdempotencyStore.class);
    private final DoctorClient doctors = mock(DoctorClient.class);
    private final PatientClient patients = mock(PatientClient.class);
    private final OutboxPublisher outbox = mock(OutboxPublisher.class);
    private final BookRequest request = new BookRequest(1L, 10L, null);
    private final SlotInfo slot = new SlotInfo(10L, 2L, Instant.parse("2030-01-01T01:00:00Z"), Instant.parse("2030-01-01T01:30:00Z"));
    private BookingService service;

    @BeforeEach
    void setUp() {
        service = new BookingService(repository, idempotency, doctors, patients, outbox,
                new TransactionTemplate(mock(PlatformTransactionManager.class)));
        when(idempotency.claim(anyLong(), anyString(), anyString())).thenReturn(Optional.empty());
        when(patients.exists(1L)).thenReturn(true);
        when(doctors.hold(eq(10L), anyString())).thenReturn(slot);
    }

    @Test
    void sameKeyWithDifferentBodyIsRejected() {
        when(idempotency.claim(anyLong(), anyString(), anyString()))
                .thenReturn(Optional.of(new IdempotencyStore.Claim("other-hash", 5L)));

        assertThatThrownBy(() -> service.book("k1", request)).isInstanceOf(BusinessException.class);
        verify(doctors, never()).hold(anyLong(), anyString());
    }

    @Test
    void releasesSlotAndAbandonsKeyWhenSaveFails() {
        when(repository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> service.book("k1", request)).isInstanceOf(DataIntegrityViolationException.class);

        ArgumentCaptor<String> ref = ArgumentCaptor.forClass(String.class);
        verify(doctors).hold(eq(10L), ref.capture());
        verify(doctors).release(10L, ref.getValue());
        verify(idempotency).abandon(1L, "k1");
    }

    @Test
    void unavailableDoctorServiceBecomes503() {
        when(doctors.hold(eq(10L), anyString())).thenThrow(new ResourceAccessException("timeout"));

        assertThatThrownBy(() -> service.book("k1", request))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getStatus().value()).isEqualTo(503));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void missingKeyIsRejected() {
        assertThatThrownBy(() -> service.book(" ", request)).isInstanceOf(BusinessException.class);
    }
}
