package vn.hospital.doctor;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class Dtos {
    private Dtos() {
    }

    public record SpecialtyRequest(@NotBlank @Size(max = 20) String code, @NotBlank @Size(max = 100) String name) {
    }

    public record SpecialtyResponse(Long id, String code, String name) {
        static SpecialtyResponse from(Specialty s) {
            return new SpecialtyResponse(s.getId(), s.getCode(), s.getName());
        }
    }

    public record DoctorRequest(@NotBlank @Size(max = 100) String fullName, @NotNull Long specialtyId) {
    }

    public record DoctorResponse(Long id, String fullName, String specialtyCode, String specialtyName) {
        static DoctorResponse from(Doctor d) {
            return new DoctorResponse(d.getId(), d.getFullName(), d.getSpecialty().getCode(), d.getSpecialty().getName());
        }
    }

    public record SlotRequest(@NotNull @Future Instant startTime, @NotNull @Future Instant endTime) {
    }

    public record SlotResponse(Long id, Long doctorId, Instant startTime, Instant endTime, ScheduleSlot.Status status) {
        static SlotResponse from(ScheduleSlot s) {
            return new SlotResponse(s.getId(), s.getDoctorId(), s.getStartTime(), s.getEndTime(), s.getStatus());
        }
    }

    public record HoldRequest(@NotBlank @Size(max = 64) String holderRef) {
    }
}
