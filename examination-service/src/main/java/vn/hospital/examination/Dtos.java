package vn.hospital.examination;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

public final class Dtos {
    private Dtos() {
    }

    public record ExaminationRequest(@NotNull @Positive Long appointmentId, @NotBlank @Size(max = 500) String diagnosis,
            @Size(max = 1000) String notes, @Positive @Digits(integer = 10, fraction = 2) BigDecimal fee) {
    }

    public record ExaminationView(Long id, Long appointmentId, Long patientId, Long doctorId, String diagnosis, String notes,
            BigDecimal fee, Instant createdAt) {
        static ExaminationView from(Examination e) {
            return new ExaminationView(e.getId(), e.getAppointmentId(), e.getPatientId(), e.getDoctorId(),
                    e.getDiagnosis(), e.getNotes(), e.getFee(), e.getCreatedAt());
        }
    }
}
