package vn.hospital.notification;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import vn.hospital.common.messaging.EventDispatcher;
import vn.hospital.common.messaging.Topology;

@Component
public class NotificationListener {
    private final EventDispatcher dispatcher;
    private final NotificationService service;

    public NotificationListener(EventDispatcher dispatcher, NotificationService service) {
        this.dispatcher = dispatcher;
        this.service = service;
    }

    @RabbitListener(queues = Topology.Q_NOTIFICATION)
    public void onEvent(Message message) {
        dispatcher.dispatch(message, service::handle);
    }
}
