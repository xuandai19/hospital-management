package vn.hospital.doctor;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "doctors")
public class Doctor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String fullName;
    @ManyToOne(optional = false)
    private Specialty specialty;
    private boolean active = true;

    protected Doctor() {
    }

    public Doctor(String fullName, Specialty specialty) {
        update(fullName, specialty);
    }

    public final void update(String newName, Specialty newSpecialty) {
        this.fullName = newName;
        this.specialty = newSpecialty;
    }

    public void deactivate() {
        this.active = false;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public Specialty getSpecialty() {
        return specialty;
    }

    public boolean isActive() {
        return active;
    }
}
