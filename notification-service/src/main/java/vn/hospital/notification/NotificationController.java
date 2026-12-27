package vn.hospital.notification;

import java.time.Instant;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.hospital.common.web.PageResponse;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationRepository notifications;

    public NotificationController(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    public record NotificationView(Long id, Long patientId, String type, String message, Instant createdAt) {
        static NotificationView from(Notification n) {
            return new NotificationView(n.getId(), n.getPatientId(), n.getType(), n.getMessage(), n.getCreatedAt());
        }
    }

    @GetMapping
    public PageResponse<NotificationView> list(@RequestParam(required = false) Long patientId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        PageRequest request = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100), Sort.by("id").descending());
        return PageResponse.of(patientId == null
                ? notifications.findAll(request)
                : notifications.findByPatientId(patientId, request), NotificationView::from);
    }
}
