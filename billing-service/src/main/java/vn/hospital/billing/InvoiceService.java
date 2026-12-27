package vn.hospital.billing;

import java.math.BigDecimal;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.hospital.common.error.BusinessException;
import vn.hospital.common.messaging.EventEnvelope;
import vn.hospital.common.messaging.OutboxPublisher;
import vn.hospital.common.messaging.ProcessedEventStore;
import vn.hospital.common.messaging.Topology;
import vn.hospital.common.web.PageResponse;

@Service
@Transactional
public class InvoiceService {
    private static final Logger log = LoggerFactory.getLogger(InvoiceService.class);

    private final InvoiceRepository invoices;
    private final ProcessedEventStore processed;
    private final OutboxPublisher outbox;

    public InvoiceService(InvoiceRepository invoices, ProcessedEventStore processed, OutboxPublisher outbox) {
        this.invoices = invoices;
        this.processed = processed;
        this.outbox = outbox;
    }

    /** Chống tạo hoá đơn trùng ở 2 lớp: eventId đã xử lý và UNIQUE(examination_id). */
    public void createFrom(EventEnvelope event) {
        if (!processed.firstTime("billing-exam", event.eventId())) {
            log.info("Duplicate event ignored id={}", event.eventId());
            return;
        }
        long examinationId = event.longValue("examinationId");
        if (invoices.existsByExaminationId(examinationId)) {
            return;
        }
        Invoice saved = invoices.saveAndFlush(new Invoice(examinationId, event.longValue("appointmentId"),
                event.longValue("patientId"), new BigDecimal(event.text("amount"))));
        outbox.publish(Topology.INVOICE_CREATED, payload(saved));
        log.info("Invoice created id={} examinationId={}", saved.getId(), examinationId);
    }

    public InvoiceView pay(long id, String key) {
        if (key == null || key.isBlank() || key.length() > 80) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_IDEMPOTENCY_KEY",
                    "Header Idempotency-Key bắt buộc, tối đa 80 ký tự");
        }
        Invoice invoice = find(id);
        if (invoice.pay(key)) {
            outbox.publish(Topology.INVOICE_PAID, payload(invoice));
            log.info("Invoice paid id={}", id);
        }
        return InvoiceView.from(invoice);
    }

    @Transactional(readOnly = true)
    public InvoiceView get(long id) {
        return InvoiceView.from(find(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<InvoiceView> list(Long patientId, int page, int size) {
        PageRequest request = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100), Sort.by("id").descending());
        return PageResponse.of(patientId == null
                ? invoices.findAll(request)
                : invoices.findByPatientId(patientId, request), InvoiceView::from);
    }

    private Invoice find(long id) {
        return invoices.findById(id).orElseThrow(() -> BusinessException.notFound("Không tìm thấy hoá đơn id=" + id));
    }

    private static Map<String, Object> payload(Invoice invoice) {
        return Map.of("invoiceId", invoice.getId(), "patientId", invoice.getPatientId(), "amount", invoice.getAmount());
    }
}
