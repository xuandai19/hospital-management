package vn.hospital.billing;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    boolean existsByExaminationId(Long examinationId);

    Page<Invoice> findByPatientId(Long patientId, Pageable pageable);
}
