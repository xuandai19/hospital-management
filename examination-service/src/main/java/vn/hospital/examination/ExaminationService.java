package vn.hospital.examination;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClientException;
import vn.hospital.common.error.BusinessException;
import vn.hospital.common.messaging.OutboxPublisher;
import vn.hospital.common.messaging.Topology;
import vn.hospital.common.web.PageResponse;
import vn.hospital.examination.Dtos.ExaminationRequest;
import vn.hospital.examination.Dtos.ExaminationView;

@Service
public class ExaminationService {
    private static final Logger log = LoggerFactory.getLogger(ExaminationService.class);

    private final ExaminationRepository examinations;
    private final AppointmentClient appointments;
    private final OutboxPublisher outbox;
    private final TransactionTemplate tx;
    private final BigDecimal defaultFee;

    public ExaminationService(ExaminationRepository examinations, AppointmentClient appointments, OutboxPublisher outbox,
            TransactionTemplate tx, @Value("${hospital.exam.default-fee}") BigDecimal defaultFee) {
        this.examinations = examinations;
        this.appointments = appointments;
        this.outbox = outbox;
        this.tx = tx;
        this.defaultFee = defaultFee;
    }

    public record Result(ExaminationView examination, boolean replayed) {
    }

    /** Idempotent theo appointmentId: mỗi lịch hẹn chỉ có một kết quả khám. */
    public Result record(ExaminationRequest request) {
        Optional<Examination> existing = examinations.findByAppointmentId(request.appointmentId());
        if (existing.isPresent()) {
            return new Result(ExaminationView.from(existing.get()), true);
        }
        AppointmentClient.AppointmentInfo appointment = fetch(request.appointmentId());
        if (!"CONFIRMED".equals(appointment.status())) {
            throw BusinessException.conflict("APPOINTMENT_NOT_CONFIRMED", "Chỉ ghi kết quả cho lịch đã xác nhận");
        }
        ExaminationView view = tx.execute(s -> {
            Examination saved = examinations.saveAndFlush(new Examination(appointment.id(), appointment.patientId(),
                    appointment.doctorId(), request.diagnosis(), request.notes(),
                    request.fee() == null ? defaultFee : request.fee()));
            // Sự kiện cố ý không mang chẩn đoán/ghi chú.
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("examinationId", saved.getId());
            data.put("appointmentId", saved.getAppointmentId());
            data.put("patientId", saved.getPatientId());
            data.put("doctorId", saved.getDoctorId());
            data.put("amount", saved.getFee());
            outbox.publish(Topology.EXAMINATION_COMPLETED, data);
            log.info("Examination recorded id={} appointmentId={}", saved.getId(), saved.getAppointmentId());
            return ExaminationView.from(saved);
        });
        return new Result(view, false);
    }

    public ExaminationView get(long id) {
        return examinations.findById(id).map(ExaminationView::from)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy kết quả khám id=" + id));
    }

    public PageResponse<ExaminationView> list(Long patientId, int page, int size) {
        PageRequest request = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100), Sort.by("id").descending());
        return PageResponse.of(patientId == null
                ? examinations.findAll(request)
                : examinations.findByPatientId(patientId, request), ExaminationView::from);
    }

    private AppointmentClient.AppointmentInfo fetch(long id) {
        try {
            return appointments.get(id);
        } catch (RestClientException | CallNotPermittedException e) {
            log.warn("appointment-service unavailable: {}", e.getMessage());
            throw BusinessException.unavailable("appointment-service tạm thời không sẵn sàng");
        }
    }
}
