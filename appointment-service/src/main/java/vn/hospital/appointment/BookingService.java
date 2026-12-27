package vn.hospital.appointment;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClientException;
import vn.hospital.appointment.Dtos.AppointmentView;
import vn.hospital.appointment.Dtos.BookRequest;
import vn.hospital.appointment.Dtos.BookingResult;
import vn.hospital.common.error.BusinessException;
import vn.hospital.common.messaging.OutboxPublisher;
import vn.hospital.common.messaging.Topology;
import vn.hospital.common.web.PageResponse;

/**
 * Lời gọi HTTP luôn nằm NGOÀI transaction DB (không giữ connection khi chờ mạng);
 * phần ghi cục bộ (lịch hẹn + idempotency + outbox) nằm trong một transaction.
 */
@Service
public class BookingService {
    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final AppointmentRepository appointments;
    private final IdempotencyStore idempotency;
    private final DoctorClient doctors;
    private final PatientClient patients;
    private final OutboxPublisher outbox;
    private final TransactionTemplate tx;

    public BookingService(AppointmentRepository appointments, IdempotencyStore idempotency, DoctorClient doctors,
            PatientClient patients, OutboxPublisher outbox, TransactionTemplate tx) {
        this.appointments = appointments;
        this.idempotency = idempotency;
        this.doctors = doctors;
        this.patients = patients;
        this.outbox = outbox;
        this.tx = tx;
    }

    public BookingResult book(String key, BookRequest request) {
        if (key == null || key.isBlank() || key.length() > 80) {
            throw new BusinessException(org.springframework.http.HttpStatus.BAD_REQUEST, "INVALID_IDEMPOTENCY_KEY",
                    "Header Idempotency-Key bắt buộc, tối đa 80 ký tự");
        }
        long patientId = request.patientId();
        String hash = sha256(patientId + "|" + request.slotId() + "|" + Objects.toString(request.note(), ""));
        Optional<IdempotencyStore.Claim> existing = tx.execute(s -> idempotency.claim(patientId, key, hash));
        if (existing.isPresent()) {
            return replay(existing.get(), hash);
        }
        try {
            return new BookingResult(createNew(key, request), false);
        } catch (RuntimeException e) {
            tx.executeWithoutResult(s -> idempotency.abandon(patientId, key));
            throw e;
        }
    }

    private BookingResult replay(IdempotencyStore.Claim claim, String hash) {
        if (!claim.requestHash().equals(hash)) {
            throw BusinessException.unprocessable("IDEMPOTENCY_KEY_REUSED", "Idempotency-Key đã dùng cho nội dung khác");
        }
        if (claim.appointmentId() == null) {
            throw BusinessException.conflict("REQUEST_IN_PROGRESS", "Yêu cầu này đang được xử lý");
        }
        return new BookingResult(AppointmentView.from(find(claim.appointmentId())), true);
    }

    private AppointmentView createNew(String key, BookRequest request) {
        long patientId = request.patientId();
        if (!remote(() -> patients.exists(patientId))) {
            throw BusinessException.notFound("Không tìm thấy bệnh nhân id=" + patientId);
        }
        // holderRef suy ra từ khoá idempotency: client gửi lại sau sự cố sẽ giữ lại đúng slot cũ.
        String holderRef = ref(patientId + ":" + key);
        try {
            SlotInfo slot = remote(() -> doctors.hold(request.slotId(), holderRef));
            return tx.execute(s -> {
                Appointment saved = appointments.saveAndFlush(new Appointment(patientId, slot, holderRef, request.note()));
                idempotency.complete(patientId, key, saved.getId());
                outbox.publish(Topology.APPOINTMENT_BOOKED, payload(saved));
                log.info("Appointment booked id={} slotId={}", saved.getId(), saved.getSlotId());
                return AppointmentView.from(saved);
            });
        } catch (RuntimeException e) {
            releaseIfUnused(request.slotId(), holderRef);
            throw e;
        }
    }

    public AppointmentView reschedule(long id, long newSlotId) {
        Appointment current = find(id);
        current.requireActive();
        if (current.getSlotId() == newSlotId) {
            return AppointmentView.from(current);
        }
        long expectedVersion = current.getVersion();
        String holderRef = ref(id + ":" + expectedVersion + ":" + newSlotId);
        try {
            SlotInfo slot = remote(() -> doctors.hold(newSlotId, holderRef));
            return tx.execute(s -> {
                Appointment appointment = find(id);
                if (appointment.getVersion() != expectedVersion) {
                    throw BusinessException.conflict("CONCURRENT_UPDATE", "Lịch vừa được cập nhật, hãy thử lại");
                }
                Map<String, Object> released = released(appointment);
                appointment.reschedule(slot, holderRef);
                appointments.saveAndFlush(appointment);
                Map<String, Object> data = payload(appointment);
                data.putAll(released);
                outbox.publish(Topology.APPOINTMENT_RESCHEDULED, data);
                log.info("Appointment rescheduled id={} slotId={}", id, newSlotId);
                return AppointmentView.from(appointment);
            });
        } catch (RuntimeException e) {
            releaseIfUnused(newSlotId, holderRef);
            throw e;
        }
    }

    public AppointmentView confirm(long id) {
        return tx.execute(s -> {
            Appointment appointment = find(id);
            if (appointment.confirm()) {
                outbox.publish(Topology.APPOINTMENT_CONFIRMED, payload(appointment));
                log.info("Appointment confirmed id={}", id);
            }
            return AppointmentView.from(appointment);
        });
    }

    public AppointmentView cancel(long id) {
        return tx.execute(s -> {
            Appointment appointment = find(id);
            if (appointment.cancel()) {
                Map<String, Object> data = payload(appointment);
                data.putAll(released(appointment));
                outbox.publish(Topology.APPOINTMENT_CANCELLED, data);
                log.info("Appointment cancelled id={}", id);
            }
            return AppointmentView.from(appointment);
        });
    }

    public AppointmentView get(long id) {
        return AppointmentView.from(find(id));
    }

    public PageResponse<AppointmentView> list(Long patientId, int page, int size) {
        PageRequest request = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100), Sort.by("id").descending());
        return PageResponse.of(patientId == null
                ? appointments.findAll(request)
                : appointments.findByPatientId(patientId, request), AppointmentView::from);
    }

    private Appointment find(long id) {
        return appointments.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy lịch hẹn id=" + id));
    }

    private <T> T remote(Supplier<T> call) {
        try {
            return call.get();
        } catch (RestClientException | CallNotPermittedException e) {
            log.warn("Dependency call failed: {}", e.getMessage());
            throw BusinessException.unavailable("Dịch vụ phụ thuộc tạm thời không sẵn sàng, hãy thử lại");
        }
    }

    /** Bù trừ best-effort; không nhả nếu một lịch đang hoạt động vẫn dùng holderRef này. */
    private void releaseIfUnused(long slotId, String holderRef) {
        try {
            if (!appointments.existsByHolderRefAndStatusIn(holderRef, Appointment.ACTIVE)) {
                doctors.release(slotId, holderRef);
            }
        } catch (RuntimeException e) {
            log.warn("Could not release slotId={}; client retry with the same key will reuse it", slotId);
        }
    }

    private static Map<String, Object> payload(Appointment a) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("appointmentId", a.getId());
        data.put("patientId", a.getPatientId());
        data.put("doctorId", a.getDoctorId());
        data.put("startTime", a.getStartTime().toString());
        return data;
    }

    private static Map<String, Object> released(Appointment a) {
        return Map.of("releasedSlotId", a.getSlotId(), "releasedHolderRef", a.getHolderRef());
    }

    private static String ref(String seed) {
        return UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8)).toString();
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
