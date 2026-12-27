package vn.hospital.examination;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExaminationRepository extends JpaRepository<Examination, Long> {
    Optional<Examination> findByAppointmentId(Long appointmentId);

    Page<Examination> findByPatientId(Long patientId, Pageable pageable);
}
