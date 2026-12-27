package vn.hospital.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.hospital.common.messaging.EventEnvelope;
import vn.hospital.common.messaging.ProcessedEventStore;
import vn.hospital.common.messaging.Topology;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notifications;
    private final ProcessedEventStore processed;

    public NotificationService(NotificationRepository notifications, ProcessedEventStore processed) {
        this.notifications = notifications;
        this.processed = processed;
    }

    @Transactional
    public void handle(EventEnvelope event) {
        if (!processed.firstTime("notification", event.eventId())) {
            log.info("Duplicate event ignored id={}", event.eventId());
            return;
        }
        long patientId = event.longValue("patientId");
        notifications.save(new Notification(patientId, event.type(), compose(event)));
        log.info("SIMULATED notification sent type={} patientId={}", event.type(), patientId);
    }

    private static String compose(EventEnvelope event) {
        return switch (event.type()) {
            case Topology.APPOINTMENT_BOOKED -> "Đã đặt lịch #" + event.longValue("appointmentId") + " lúc " + event.text("startTime");
            case Topology.APPOINTMENT_CONFIRMED -> "Lịch #" + event.longValue("appointmentId") + " đã được xác nhận";
            case Topology.APPOINTMENT_RESCHEDULED ->
                    "Lịch #" + event.longValue("appointmentId") + " đã đổi sang " + event.text("startTime");
            case Topology.APPOINTMENT_CANCELLED -> "Lịch #" + event.longValue("appointmentId") + " đã huỷ";
            case Topology.INVOICE_CREATED ->
                    "Hoá đơn #" + event.longValue("invoiceId") + " số tiền " + event.text("amount") + " VND";
            case Topology.INVOICE_PAID -> "Hoá đơn #" + event.longValue("invoiceId") + " đã thanh toán";
            default -> "Cập nhật mới: " + event.type();
        };
    }
}
