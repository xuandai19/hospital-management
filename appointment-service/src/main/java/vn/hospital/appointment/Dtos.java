package vn.hospital.appointment;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class Dtos {
    private Dtos() {
    }

    public record BookRequest(@NotNull @Positive Long patientId, @NotNull @Positive Long slotId, @Size(max = 255) String note) {
    }

    public record RescheduleRequest(@NotNull @Positive Long slotId) {
    }

    public record AppointmentView(Long id, Long patientId, Long doctorId, Long slotId, Instant startTime, Instant endTime,
            Appointment.Status status, String note) {
        static AppointmentView from(Appointment a) {
            return new AppointmentView(a.getId(), a.getPatientId(), a.getDoctorId(), a.getSlotId(),
                    a.getStartTime(), a.getEndTime(), a.getStatus(), a.getNote());
        }
    }

    /** replayed = true khi trả lại kết quả cũ cho cùng Idempotency-Key. */
    public record BookingResult(AppointmentView appointment, boolean replayed) {
    }
}
