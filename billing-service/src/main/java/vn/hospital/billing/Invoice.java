package vn.hospital.billing;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import vn.hospital.common.error.BusinessException;

@Entity
@Table(name = "invoices")
public class Invoice {
    public enum Status { UNPAID, PAID }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long examinationId;
    private Long appointmentId;
    private Long patientId;
    private BigDecimal amount;
    @Enumerated(EnumType.STRING)
    private Status status = Status.UNPAID;
    private String paymentRef;
    private Instant paidAt;
    @Version
    private long version;
    @Column(updatable = false)
    private Instant createdAt = Instant.now();

    protected Invoice() {
    }

    public Invoice(Long examinationId, Long appointmentId, Long patientId, BigDecimal amount) {
        this.examinationId = examinationId;
        this.appointmentId = appointmentId;
        this.patientId = patientId;
        this.amount = amount;
    }

    /** @return false nếu đã thanh toán bằng đúng khoá này (gửi lặp). */
    public boolean pay(String reference) {
        if (status == Status.PAID) {
            if (reference.equals(paymentRef)) {
                return false;
            }
            throw BusinessException.conflict("ALREADY_PAID", "Hoá đơn đã được thanh toán");
        }
        status = Status.PAID;
        paymentRef = reference;
        paidAt = Instant.now();
        return true;
    }

    public Long getId() {
        return id;
    }

    public Long getExaminationId() {
        return examinationId;
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public Long getPatientId() {
        return patientId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Status getStatus() {
        return status;
    }

    public Instant getPaidAt() {
        return paidAt;
    }
}
