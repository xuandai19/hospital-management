package vn.hospital.examination;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.hospital.common.web.CallerContext;
import vn.hospital.common.web.PageResponse;
import vn.hospital.examination.Dtos.ExaminationRequest;
import vn.hospital.examination.Dtos.ExaminationView;

@RestController
@RequestMapping("/api/examinations")
public class ExaminationController {
    private final ExaminationService service;

    public ExaminationController(ExaminationService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ExaminationView> record(@Valid @RequestBody ExaminationRequest request) {
        ExaminationService.Result result = service.record(request);
        return ResponseEntity.status(result.replayed() ? HttpStatus.OK : HttpStatus.CREATED).body(result.examination());
    }

    @GetMapping("/{id}")
    public ExaminationView get(@PathVariable long id) {
        ExaminationView view = service.get(id);
        CallerContext.requirePatientAccess(view.patientId());
        return view;
    }

    @GetMapping
    public PageResponse<ExaminationView> list(@RequestParam(required = false) Long patientId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.list(CallerContext.scopePatientId(patientId), page, size);
    }
}
