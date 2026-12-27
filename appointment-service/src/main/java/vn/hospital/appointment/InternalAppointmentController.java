package vn.hospital.appointment;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import vn.hospital.appointment.Dtos.AppointmentView;

@RestController
public class InternalAppointmentController {
    private final BookingService service;

    public InternalAppointmentController(BookingService service) {
        this.service = service;
    }

    @GetMapping("/internal/appointments/{id}")
    public AppointmentView get(@PathVariable long id) {
        return service.get(id);
    }
}
