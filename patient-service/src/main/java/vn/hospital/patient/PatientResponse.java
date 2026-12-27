package vn.hospital.patient;

import java.time.LocalDate;

public record PatientResponse(Long id, String code, String fullName, LocalDate dateOfBirth,
        Patient.Gender gender, String phone, String address) {

    static PatientResponse from(Patient p) {
        return new PatientResponse(p.getId(), "BN-%06d".formatted(p.getId()), p.getFullName(),
                p.getDateOfBirth(), p.getGender(), p.getPhone(), p.getAddress());
    }
}
