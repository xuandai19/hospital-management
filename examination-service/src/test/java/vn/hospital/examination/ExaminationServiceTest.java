package vn.hospital.examination;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.hospital.common.error.BusinessException;
import vn.hospital.common.messaging.OutboxPublisher;

class ExaminationServiceTest {
    private final ExaminationRepository repository = mock(ExaminationRepository.class);
    private final AppointmentClient client = mock(AppointmentClient.class);
    private final OutboxPublisher outbox = mock(OutboxPublisher.class);
    private final ExaminationService service = new ExaminationService(repository, client, outbox,
            new TransactionTemplate(mock(PlatformTransactionManager.class)), new BigDecimal("200000"));

    @Test
    void refusesUnconfirmedAppointment() {
        when(repository.findByAppointmentId(3L)).thenReturn(Optional.empty());
        when(client.get(3L)).thenReturn(new AppointmentClient.AppointmentInfo(3L, 1L, 2L, "PENDING"));

        assertThatThrownBy(() -> service.record(new Dtos.ExaminationRequest(3L, "demo", null, null)))
                .isInstanceOf(BusinessException.class);
        verify(repository, never()).saveAndFlush(any());
        verify(outbox, never()).publish(any(), any());
    }
}
