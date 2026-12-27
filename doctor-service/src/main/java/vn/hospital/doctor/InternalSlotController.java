package vn.hospital.doctor;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.hospital.doctor.Dtos.HoldRequest;
import vn.hospital.doctor.Dtos.SlotResponse;

/** API nội bộ: nằm ngoài /api nên gateway không định tuyến tới. */
@RestController
@RequestMapping("/internal/slots")
public class InternalSlotController {
    private final SlotService slots;

    public InternalSlotController(SlotService slots) {
        this.slots = slots;
    }

    @PostMapping("/{slotId}/hold")
    public SlotResponse hold(@PathVariable long slotId, @Valid @RequestBody HoldRequest request) {
        return slots.hold(slotId, request.holderRef());
    }

    @PostMapping("/{slotId}/release")
    public void release(@PathVariable long slotId, @Valid @RequestBody HoldRequest request) {
        slots.release(slotId, request.holderRef());
    }
}
