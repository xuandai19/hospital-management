package vn.hospital.billing;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import vn.hospital.common.messaging.EventDispatcher;
import vn.hospital.common.messaging.Topology;

@Component
public class ExaminationCompletedListener {
    private final EventDispatcher dispatcher;
    private final InvoiceService invoices;

    public ExaminationCompletedListener(EventDispatcher dispatcher, InvoiceService invoices) {
        this.dispatcher = dispatcher;
        this.invoices = invoices;
    }

    @RabbitListener(queues = Topology.Q_BILLING_EXAM)
    public void onExaminationCompleted(Message message) {
        dispatcher.dispatch(message, invoices::createFrom);
    }
}
