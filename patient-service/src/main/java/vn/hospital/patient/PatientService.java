package vn.hospital.patient;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.hospital.common.error.BusinessException;
import vn.hospital.common.web.PageResponse;

@Service
@Transactional
public class PatientService {
    private static final Logger log = LoggerFactory.getLogger(PatientService.class);
    private final PatientRepository patients;

    public PatientService(PatientRepository patients) {
        this.patients = patients;
    }

    @Transactional(readOnly = true)
    public PageResponse<PatientResponse> list(int page, int size) {
        PageRequest request = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100), Sort.by("id"));
        return PageResponse.of(patients.findByActiveTrue(request), PatientResponse::from);
    }

    @Transactional(readOnly = true)
    public PatientResponse get(long id) {
        return PatientResponse.from(find(id));
    }

    public PatientResponse create(PatientRequest r) {
        if (patients.existsByPhone(r.phone())) {
            throw BusinessException.conflict("PHONE_EXISTS", "Số điện thoại đã được đăng ký");
        }
        Patient saved = patients.save(new Patient(r.fullName(), r.dateOfBirth(), r.gender(), r.phone(), r.address()));
        log.info("Patient created id={}", saved.getId());
        return PatientResponse.from(saved);
    }

    public PatientResponse update(long id, PatientRequest r) {
        Patient patient = find(id);
        if (patients.existsByPhoneAndIdNot(r.phone(), id)) {
            throw BusinessException.conflict("PHONE_EXISTS", "Số điện thoại đã được đăng ký");
        }
        patient.update(r.fullName(), r.dateOfBirth(), r.gender(), r.phone(), r.address());
        log.info("Patient updated id={}", id);
        return PatientResponse.from(patient);
    }

    public void delete(long id) {
        find(id).deactivate();
        log.info("Patient deactivated id={}", id);
    }

    private Patient find(long id) {
        return patients.findByIdAndActiveTrue(id)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy bệnh nhân id=" + id));
    }
}
