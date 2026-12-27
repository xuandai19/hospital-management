package vn.hospital.doctor;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    List<Doctor> findByActiveTrueOrderById();

    List<Doctor> findByActiveTrueAndSpecialtyCodeOrderById(String code);

    Optional<Doctor> findByIdAndActiveTrue(Long id);
}
