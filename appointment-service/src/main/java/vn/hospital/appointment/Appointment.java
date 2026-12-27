package vn.hospital.appointment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.List;
import vn.hospital.common.error.BusinessException;

/** Vòng đời: PENDING -> CONFIRMED -> COMPLETED; PENDING/CONFIRMED -> CANCELLED; đổi lịch quay về PENDING. */
@Entity
@Table(name = "appointments")
public class Appointment {
    public enum Status { PENDING, CONFIRMED, COMPLETED, CANCELLED }

    public static final List<Status> ACTIVE = List.of(Status.PENDING, Status.CONFIRMED);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long patientId;
    private Long doctorId;
    private Long slotId;
    private Instant startTime;
    private Instant endTime;
    @Enumerated(EnumType.STRING)
    private Status status = Status.PENDING;
    private String holderRef;
    private String note;
    @Version
    private long version;
    @Column(updatable = false)
    private Instant createdAt = Instant.now();
    private Instant updatedAt = createdAt;

    protected Appointment() {
    }

    public Appointment(Long patientId, SlotInfo slot, String holderRef, String note) {
        this.patientId = patientId;
        this.note = note;
        assign(slot, holderRef);
    }

    private void assign(SlotInfo slot, String newHolderRef) {
        this.doctorId = slot.doctorId();
        this.slotId = slot.id();
        this.startTime = slot.startTime();
        this.endTime = slot.endTime();
        this.holderRef = newHolderRef;
    }

    public void requireActive() {
        if (!ACTIVE.contains(status)) {
            throw BusinessException.conflict("INVALID_STATE", "Không thể thay đổi lịch đang ở trạng thái " + status);
        }
    }

    /** @return false nếu lịch đã được xác nhận trước đó (gọi lặp). */
    public boolean confirm() {
        if (status == Status.CONFIRMED) {
            return false;
        }
        requireActive();
        moveTo(Status.CONFIRMED);
        return true;
    }

    /** @return false nếu lịch đã huỷ trước đó (gọi lặp). */
    public boolean cancel() {
        if (status == Status.CANCELLED) {
            return false;
        }
        requireActive();
        moveTo(Status.CANCELLED);
        return true;
    }

    public void reschedule(SlotInfo slot, String newHolderRef) {
        requireActive();
        assign(slot, newHolderRef);
        moveTo(Status.PENDING);
    }

    /** @return true nếu chuyển được sang COMPLETED. */
    public boolean complete() {
        if (status != Status.CONFIRMED) {
            return false;
        }
        moveTo(Status.COMPLETED);
        return true;
    }

    private void moveTo(Status next) {
        this.status = next;
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getPatientId() {
        return patientId;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public Long getSlotId() {
        return slotId;
    }

    public Instant getStartTime() {
        return startTime;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public Status getStatus() {
        return status;
    }

    public String getHolderRef() {
        return holderRef;
    }

    public String getNote() {
        return note;
    }

    public long getVersion() {
        return version;
    }
}
