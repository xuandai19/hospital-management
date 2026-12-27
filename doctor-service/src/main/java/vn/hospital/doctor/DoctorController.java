package vn.hospital.doctor;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.hospital.doctor.Dtos.DoctorRequest;
import vn.hospital.doctor.Dtos.DoctorResponse;
import vn.hospital.doctor.Dtos.SlotRequest;
import vn.hospital.doctor.Dtos.SlotResponse;
import vn.hospital.doctor.Dtos.SpecialtyRequest;
import vn.hospital.doctor.Dtos.SpecialtyResponse;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {
    private final DoctorService doctors;
    private final SlotService slots;

    public DoctorController(DoctorService doctors, SlotService slots) {
        this.doctors = doctors;
        this.slots = slots;
    }

    @GetMapping
    public List<DoctorResponse> list(@RequestParam(required = false) String specialty) {
        return doctors.list(specialty);
    }

    @GetMapping("/{id}")
    public DoctorResponse get(@PathVariable long id) {
        return doctors.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DoctorResponse create(@Valid @RequestBody DoctorRequest request) {
        return doctors.create(request);
    }

    @PutMapping("/{id}")
    public DoctorResponse update(@PathVariable long id, @Valid @RequestBody DoctorRequest request) {
        return doctors.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        doctors.delete(id);
    }

    @GetMapping("/specialties")
    public List<SpecialtyResponse> specialties() {
        return doctors.listSpecialties();
    }

    @PostMapping("/specialties")
    @ResponseStatus(HttpStatus.CREATED)
    public SpecialtyResponse createSpecialty(@Valid @RequestBody SpecialtyRequest request) {
        return doctors.createSpecialty(request);
    }

    @GetMapping("/{id}/slots")
    public List<SlotResponse> slots(@PathVariable long id, @RequestParam(required = false) LocalDate date,
            @RequestParam(defaultValue = "true") boolean available) {
        return slots.list(id, date, available);
    }

    @PostMapping("/{id}/slots")
    @ResponseStatus(HttpStatus.CREATED)
    public SlotResponse createSlot(@PathVariable long id, @Valid @RequestBody SlotRequest request) {
        return slots.create(id, request);
    }
}
