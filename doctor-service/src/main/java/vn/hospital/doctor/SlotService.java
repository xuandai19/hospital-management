package vn.hospital.doctor;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.hospital.common.error.BusinessException;
import vn.hospital.doctor.Dtos.SlotRequest;
import vn.hospital.doctor.Dtos.SlotResponse;

@Service
@Transactional
public class SlotService {
    private static final Logger log = LoggerFactory.getLogger(SlotService.class);
    private static final ZoneId HOSPITAL_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final ScheduleSlotRepository slots;
    private final DoctorRepository doctors;

    public SlotService(ScheduleSlotRepository slots, DoctorRepository doctors) {
        this.slots = slots;
        this.doctors = doctors;
    }

    public SlotResponse create(long doctorId, SlotRequest request) {
        requireDoctor(doctorId);
        Duration length = Duration.between(request.startTime(), request.endTime());
        if (length.isNegative() || length.isZero() || length.toHours() >= 4) {
            throw BusinessException.unprocessable("INVALID_SLOT", "Khung giờ phải dài hơn 0 và dưới 4 giờ");
        }
        if (slots.overlaps(doctorId, request.startTime(), request.endTime())) {
            throw BusinessException.conflict("SLOT_OVERLAP", "Khung giờ chồng lấn với lịch đã có");
        }
        ScheduleSlot saved = slots.save(new ScheduleSlot(doctorId, request.startTime(), request.endTime()));
        return SlotResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<SlotResponse> list(long doctorId, LocalDate date, boolean availableOnly) {
        requireDoctor(doctorId);
        Instant now = Instant.now();
        Instant from = date == null ? now : date.atStartOfDay(HOSPITAL_ZONE).toInstant();
        Instant to = from.plus(date == null ? Duration.ofDays(7) : Duration.ofDays(1).minusNanos(1000));
        return slots.findByDoctorIdAndStartTimeBetweenOrderByStartTime(doctorId, from, to).stream()
                .filter(s -> !availableOnly || s.getStatus() == ScheduleSlot.Status.AVAILABLE && s.getStartTime().isAfter(now))
                .map(SlotResponse::from)
                .toList();
    }

    /** Idempotent: gọi lại với cùng holderRef (do retry/timeout) vẫn thành công. */
    public SlotResponse hold(long slotId, String holderRef) {
        int updated = slots.hold(slotId, holderRef, Instant.now());
        ScheduleSlot slot = slots.findById(slotId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy khung giờ id=" + slotId));
        if (updated == 0 && !holderRef.equals(slot.getHolderRef())) {
            throw BusinessException.conflict("SLOT_UNAVAILABLE", "Khung giờ đã được đặt hoặc đã qua");
        }
        log.info("Slot held slotId={}", slotId);
        return SlotResponse.from(slot);
    }

    /** Chỉ nhả đúng slot đang được giữ bởi holderRef; gọi lặp lại không gây lỗi. */
    public boolean release(long slotId, String holderRef) {
        boolean released = slots.release(slotId, holderRef) == 1;
        log.info("Slot release slotId={} released={}", slotId, released);
        return released;
    }

    private void requireDoctor(long doctorId) {
        if (doctors.findByIdAndActiveTrue(doctorId).isEmpty()) {
            throw BusinessException.notFound("Không tìm thấy bác sĩ id=" + doctorId);
        }
    }
}
