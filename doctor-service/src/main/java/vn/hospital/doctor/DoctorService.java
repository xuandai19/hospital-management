package vn.hospital.doctor;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.hospital.common.error.BusinessException;
import vn.hospital.doctor.Dtos.DoctorRequest;
import vn.hospital.doctor.Dtos.DoctorResponse;
import vn.hospital.doctor.Dtos.SpecialtyRequest;
import vn.hospital.doctor.Dtos.SpecialtyResponse;

@Service
@Transactional
public class DoctorService {
    private static final Logger log = LoggerFactory.getLogger(DoctorService.class);
    private final DoctorRepository doctors;
    private final SpecialtyRepository specialties;

    public DoctorService(DoctorRepository doctors, SpecialtyRepository specialties) {
        this.doctors = doctors;
        this.specialties = specialties;
    }

    @Transactional(readOnly = true)
    public List<DoctorResponse> list(String specialtyCode) {
        List<Doctor> result = specialtyCode == null
                ? doctors.findByActiveTrueOrderById()
                : doctors.findByActiveTrueAndSpecialtyCodeOrderById(specialtyCode);
        return result.stream().map(DoctorResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public DoctorResponse get(long id) {
        return DoctorResponse.from(find(id));
    }

    public DoctorResponse create(DoctorRequest request) {
        Doctor saved = doctors.save(new Doctor(request.fullName(), specialty(request.specialtyId())));
        log.info("Doctor created id={}", saved.getId());
        return DoctorResponse.from(saved);
    }

    public DoctorResponse update(long id, DoctorRequest request) {
        Doctor doctor = find(id);
        doctor.update(request.fullName(), specialty(request.specialtyId()));
        return DoctorResponse.from(doctor);
    }

    public void delete(long id) {
        find(id).deactivate();
        log.info("Doctor deactivated id={}", id);
    }

    @Transactional(readOnly = true)
    public List<SpecialtyResponse> listSpecialties() {
        return specialties.findAll().stream().map(SpecialtyResponse::from).toList();
    }

    public SpecialtyResponse createSpecialty(SpecialtyRequest request) {
        if (specialties.existsByCode(request.code())) {
            throw BusinessException.conflict("SPECIALTY_EXISTS", "Mã chuyên khoa đã tồn tại");
        }
        return SpecialtyResponse.from(specialties.save(new Specialty(request.code(), request.name())));
    }

    private Specialty specialty(Long id) {
        return specialties.findById(id).orElseThrow(() -> BusinessException.notFound("Không tìm thấy chuyên khoa id=" + id));
    }

    private Doctor find(long id) {
        return doctors.findByIdAndActiveTrue(id)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy bác sĩ id=" + id));
    }
}
