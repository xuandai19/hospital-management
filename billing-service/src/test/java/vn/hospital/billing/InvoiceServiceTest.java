package vn.hospital.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.hospital.common.error.BusinessException;
import vn.hospital.common.messaging.EventEnvelope;
import vn.hospital.common.messaging.OutboxPublisher;
import vn.hospital.common.messaging.ProcessedEventStore;

class InvoiceServiceTest {
    private final InvoiceRepository repository = mock(InvoiceRepository.class);
    private final ProcessedEventStore processed = mock(ProcessedEventStore.class);
    private final OutboxPublisher outbox = mock(OutboxPublisher.class);
    private final InvoiceService service = new InvoiceService(repository, processed, outbox);

    @Test
    void duplicateEventCreatesNoInvoice() {
        EventEnvelope event = new EventEnvelope(UUID.randomUUID(), "examination.completed", Instant.now(), "c1",
                Map.of("examinationId", 1, "appointmentId", 2, "patientId", 3, "amount", 100));
        when(processed.firstTime(any(), any())).thenReturn(false);

        service.createFrom(event);

        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void paymentIsIdempotentPerKey() {
        Invoice invoice = new Invoice(1L, 2L, 3L, new BigDecimal("150000"));

        assertThat(invoice.pay("pay-1")).isTrue();
        assertThat(invoice.pay("pay-1")).isFalse();
        assertThatThrownBy(() -> invoice.pay("pay-2")).isInstanceOf(BusinessException.class);
    }
}
