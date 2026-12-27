package vn.hospital.appointment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.hospital.common.messaging.EventDispatcher;
import vn.hospital.common.messaging.ProcessedEventStore;
import vn.hospital.common.messaging.Topology;

@Component
public class ExaminationCompletedListener {
    private static final Logger log = LoggerFactory.getLogger(ExaminationCompletedListener.class);

    private final EventDispatcher dispatcher;
    private final ProcessedEventStore processed;
    private final AppointmentRepository appointments;

    public ExaminationCompletedListener(EventDispatcher dispatcher, ProcessedEventStore processed,
            AppointmentRepository appointments) {
        this.dispatcher = dispatcher;
        this.processed = processed;
        this.appointments = appointments;
    }

    @Transactional
    @RabbitListener(queues = Topology.Q_APPOINTMENT_EXAM)
    public void onExaminationCompleted(Message message) {
        dispatcher.dispatch(message, event -> {
            if (!processed.firstTime("appointment-exam", event.eventId())) {
                return;
            }
            long id = event.longValue("appointmentId");
            appointments.findById(id).ifPresent(appointment -> {
                if (appointment.complete()) {
                    log.info("Appointment completed id={}", id);
                } else {
                    log.warn("Appointment id={} not completed, current status={}", id, appointment.getStatus());
                }
            });
        });
    }
}
