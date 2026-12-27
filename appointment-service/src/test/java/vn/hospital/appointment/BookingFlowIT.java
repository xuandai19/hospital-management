package vn.hospital.appointment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.time.Instant;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import vn.hospital.appointment.Dtos.BookRequest;
import vn.hospital.appointment.Dtos.BookingResult;
import vn.hospital.common.messaging.Topology;

@Tag("integration")
@Testcontainers
@SpringBootTest(properties = "DB_PASSWORD=unused-overridden-by-service-connection")
class BookingFlowIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @Container
    @ServiceConnection
    static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:4.0-management-alpine");

    @MockitoBean
    DoctorClient doctors;
    @MockitoBean
    PatientClient patients;
    @Autowired
    BookingService service;
    @Autowired
    RabbitTemplate rabbit;

    private void slot(long id, String start) {
        Instant from = Instant.parse(start);
        when(doctors.hold(eq(id), anyString())).thenReturn(new SlotInfo(id, 2L, from, from.plusSeconds(1800)));
    }

    @Test
    void bookingIsIdempotentPreventsDoubleBookingAndPublishesEvent() {
        when(patients.exists(1L)).thenReturn(true);
        when(patients.exists(2L)).thenReturn(true);
        slot(100L, "2030-01-01T01:00:00Z");

        BookingResult first = service.book("key-1", new BookRequest(1L, 100L, null));
        BookingResult again = service.book("key-1", new BookRequest(1L, 100L, null));

        assertThat(again.replayed()).isTrue();
        assertThat(again.appointment().id()).isEqualTo(first.appointment().id());
        // Giả lập doctor-service lỡ cấp cùng slot cho người khác: unique index của DB vẫn chặn.
        assertThatThrownBy(() -> service.book("key-2", new BookRequest(2L, 100L, null)))
                .isInstanceOf(DataIntegrityViolationException.class);

        Message event = rabbit.receive(Topology.Q_NOTIFICATION, 10_000);
        assertThat(event).isNotNull();
        assertThat(new String(event.getBody())).contains("appointment.booked");
    }
}
