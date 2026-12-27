package vn.hospital.common.messaging;

import java.util.ArrayList;
import java.util.List;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;

/**
 * Toàn bộ exchange/queue/binding khai báo tại một chỗ và được mọi service đăng ký, nhờ đó sự kiện
 * không bị mất khi consumer chưa khởi động lần nào (queue đã tồn tại sẵn).
 */
public final class Topology {
    public static final String EXCHANGE = "hospital.events";
    public static final String DEAD_LETTER_EXCHANGE = "hospital.dlx";

    public static final String Q_DOCTOR_SLOT_RELEASE = "q.doctor.slot-release";
    public static final String Q_APPOINTMENT_EXAM = "q.appointment.examination-completed";
    public static final String Q_BILLING_EXAM = "q.billing.examination-completed";
    public static final String Q_NOTIFICATION = "q.notification.events";

    public static final String APPOINTMENT_BOOKED = "appointment.booked";
    public static final String APPOINTMENT_CONFIRMED = "appointment.confirmed";
    public static final String APPOINTMENT_RESCHEDULED = "appointment.rescheduled";
    public static final String APPOINTMENT_CANCELLED = "appointment.cancelled";
    public static final String EXAMINATION_COMPLETED = "examination.completed";
    public static final String INVOICE_CREATED = "invoice.created";
    public static final String INVOICE_PAID = "invoice.paid";

    private Topology() {
    }

    public static Declarables declarables() {
        TopicExchange events = new TopicExchange(EXCHANGE, true, false);
        DirectExchange deadLetters = new DirectExchange(DEAD_LETTER_EXCHANGE, true, false);
        List<Declarable> all = new ArrayList<>(List.of(events, deadLetters));
        bind(all, events, deadLetters, Q_DOCTOR_SLOT_RELEASE, APPOINTMENT_CANCELLED, APPOINTMENT_RESCHEDULED);
        bind(all, events, deadLetters, Q_APPOINTMENT_EXAM, EXAMINATION_COMPLETED);
        bind(all, events, deadLetters, Q_BILLING_EXAM, EXAMINATION_COMPLETED);
        bind(all, events, deadLetters, Q_NOTIFICATION, "appointment.*", "invoice.*");
        return new Declarables(all);
    }

    private static void bind(List<Declarable> all, TopicExchange events, DirectExchange deadLetters,
            String name, String... routingKeys) {
        Queue queue = QueueBuilder.durable(name)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(name)
                .build();
        Queue dlq = QueueBuilder.durable(name + ".dlq").build();
        all.add(queue);
        all.add(dlq);
        all.add(BindingBuilder.bind(dlq).to(deadLetters).with(name));
        for (String key : routingKeys) {
            all.add(BindingBuilder.bind(queue).to(events).with(key));
        }
    }
}
