package vn.hospital.patient;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record PatientRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotNull @Past LocalDate dateOfBirth,
        @NotNull Patient.Gender gender,
        @NotBlank @Pattern(regexp = "0\\d{9}", message = "phải gồm 10 chữ số, bắt đầu bằng 0") String phone,
        @Size(max = 255) String address) {
}
