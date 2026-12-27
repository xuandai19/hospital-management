package vn.hospital.doctor;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "schedule_slots")
public class ScheduleSlot {
    public enum Status { AVAILABLE, BOOKED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long doctorId;
    private Instant startTime;
    private Instant endTime;
    @Enumerated(EnumType.STRING)
    private Status status = Status.AVAILABLE;
    private String holderRef;

    protected ScheduleSlot() {
    }

    public ScheduleSlot(Long doctorId, Instant startTime, Instant endTime) {
        this.doctorId = doctorId;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public Long getId() {
        return id;
    }

    public Long getDoctorId() {
        return doctorId;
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
}
