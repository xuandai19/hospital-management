package vn.hospital.patient;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "patients")
public class Patient {
    public enum Gender { MALE, FEMALE, OTHER }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String fullName;
    private LocalDate dateOfBirth;
    @Enumerated(EnumType.STRING)
    private Gender gender;
    private String phone;
    private String address;
    private boolean active = true;
    @Column(updatable = false)
    private Instant createdAt = Instant.now();

    protected Patient() {
    }

    public Patient(String fullName, LocalDate dateOfBirth, Gender gender, String phone, String address) {
        update(fullName, dateOfBirth, gender, phone, address);
    }

    public final void update(String newName, LocalDate newDob, Gender newGender, String newPhone, String newAddress) {
        this.fullName = newName;
        this.dateOfBirth = newDob;
        this.gender = newGender;
        this.phone = newPhone;
        this.address = newAddress;
    }

    /** Xoá mềm: lịch khám và hoá đơn ở service khác vẫn tham chiếu id này. */
    public void deactivate() {
        this.active = false;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public Gender getGender() {
        return gender;
    }

    public String getPhone() {
        return phone;
    }

    public String getAddress() {
        return address;
    }

    public boolean isActive() {
        return active;
    }
}
