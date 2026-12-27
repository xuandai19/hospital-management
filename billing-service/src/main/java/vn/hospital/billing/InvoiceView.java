package vn.hospital.billing;

import java.math.BigDecimal;
import java.time.Instant;

public record InvoiceView(Long id, Long examinationId, Long appointmentId, Long patientId, BigDecimal amount,
        Invoice.Status status, Instant paidAt) {

    static InvoiceView from(Invoice i) {
        return new InvoiceView(i.getId(), i.getExaminationId(), i.getAppointmentId(), i.getPatientId(),
                i.getAmount(), i.getStatus(), i.getPaidAt());
    }
}
