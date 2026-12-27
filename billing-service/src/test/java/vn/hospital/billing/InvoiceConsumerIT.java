package vn.hospital.billing;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import vn.hospital.common.messaging.Topology;

@Tag("integration")
@Testcontainers
@SpringBootTest(properties = "DB_PASSWORD=unused-overridden-by-service-connection")
class InvoiceConsumerIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @Container
    @ServiceConnection
    static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:4.0-management-alpine");

    @Autowired
    RabbitTemplate rabbit;
    @Autowired
    InvoiceRepository invoices;

    @Test
    void redeliveredEventCreatesExactlyOneInvoice() throws InterruptedException {
        String json = """
                {"eventId":"6f1c2a9e-0000-4000-8000-000000000001","type":"examination.completed",
                 "occurredAt":"2030-01-01T00:00:00Z","correlationId":"it-1",
                 "data":{"examinationId":900,"appointmentId":1,"patientId":1,"doctorId":1,"amount":200000}}""";
        Message message = MessageBuilder.withBody(json.getBytes(StandardCharsets.UTF_8)).build();

        rabbit.send(Topology.EXCHANGE, Topology.EXAMINATION_COMPLETED, message);
        rabbit.send(Topology.EXCHANGE, Topology.EXAMINATION_COMPLETED, message);

        for (int i = 0; i < 100 && invoices.count() == 0; i++) {
            Thread.sleep(100);
        }
        Thread.sleep(1000);
        assertThat(invoices.count()).isEqualTo(1);
    }
}
