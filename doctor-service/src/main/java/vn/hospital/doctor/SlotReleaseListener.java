package vn.hospital.doctor;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.hospital.common.messaging.EventDispatcher;
import vn.hospital.common.messaging.ProcessedEventStore;
import vn.hospital.common.messaging.Topology;

/**
 * Nhả slot khi lịch bị huỷ/đổi. Đi qua hàng đợi nên vẫn đúng dù doctor-service tạm ngừng
 * đúng lúc người dùng huỷ lịch.
 */
@Component
public class SlotReleaseListener {
    private final EventDispatcher dispatcher;
    private final ProcessedEventStore processed;
    private final SlotService slots;

    public SlotReleaseListener(EventDispatcher dispatcher, ProcessedEventStore processed, SlotService slots) {
        this.dispatcher = dispatcher;
        this.processed = processed;
        this.slots = slots;
    }

    @Transactional
    @RabbitListener(queues = Topology.Q_DOCTOR_SLOT_RELEASE)
    public void onAppointmentChanged(Message message) {
        dispatcher.dispatch(message, event -> {
            if (processed.firstTime("doctor-slot-release", event.eventId())) {
                slots.release(event.longValue("releasedSlotId"), event.text("releasedHolderRef"));
            }
        });
    }
}
