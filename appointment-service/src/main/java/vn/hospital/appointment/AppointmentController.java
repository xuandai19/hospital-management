package vn.hospital.appointment;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.hospital.appointment.Dtos.AppointmentView;
import vn.hospital.appointment.Dtos.BookRequest;
import vn.hospital.appointment.Dtos.BookingResult;
import vn.hospital.appointment.Dtos.RescheduleRequest;
import vn.hospital.common.web.CallerContext;
import vn.hospital.common.web.Headers;
import vn.hospital.common.web.PageResponse;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {
    private final BookingService service;

    public AppointmentController(BookingService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<AppointmentView> book(
            @RequestHeader(value = Headers.IDEMPOTENCY_KEY, required = false) String key,
            @Valid @RequestBody BookRequest request) {
        CallerContext.requirePatientAccess(request.patientId());
        BookingResult result = service.book(key, request);
        return ResponseEntity.status(result.replayed() ? HttpStatus.OK : HttpStatus.CREATED)
                .header("Idempotent-Replayed", String.valueOf(result.replayed()))
                .body(result.appointment());
    }

    @GetMapping
    public PageResponse<AppointmentView> list(@RequestParam(required = false) Long patientId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.list(CallerContext.scopePatientId(patientId), page, size);
    }

    @GetMapping("/{id}")
    public AppointmentView get(@PathVariable long id) {
        return requireOwner(id);
    }

    @PutMapping("/{id}/confirm")
    public AppointmentView confirm(@PathVariable long id) {
        return service.confirm(id);
    }

    @PutMapping("/{id}/cancel")
    public AppointmentView cancel(@PathVariable long id) {
        requireOwner(id);
        return service.cancel(id);
    }

    @PutMapping("/{id}/reschedule")
    public AppointmentView reschedule(@PathVariable long id, @Valid @RequestBody RescheduleRequest request) {
        requireOwner(id);
        return service.reschedule(id, request.slotId());
    }

    private AppointmentView requireOwner(long id) {
        AppointmentView view = service.get(id);
        CallerContext.requirePatientAccess(view.patientId());
        return view;
    }
}
