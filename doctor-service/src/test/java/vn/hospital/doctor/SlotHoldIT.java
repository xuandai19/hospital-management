package vn.hospital.doctor;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import vn.hospital.common.error.BusinessException;

@Tag("integration")
@Testcontainers
@SpringBootTest(properties = "DB_PASSWORD=unused-overridden-by-service-connection")
class SlotHoldIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @Container
    @ServiceConnection
    static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:4.0-management-alpine");

    @Autowired
    SlotService slots;

    @Test
    void onlyOneConcurrentRequestWinsTheSlot() throws Exception {
        Instant start = Instant.now().plus(200, ChronoUnit.DAYS);
        Long slotId = slots.create(1L, new Dtos.SlotRequest(start, start.plusSeconds(1800))).id();
        AtomicInteger winners = new AtomicInteger();

        List<Callable<Void>> requests = IntStream.range(0, 10).<Callable<Void>>mapToObj(i -> () -> {
            try {
                slots.hold(slotId, "holder-" + i);
                winners.incrementAndGet();
            } catch (BusinessException expected) {
                assertThat(expected.getCode()).isEqualTo("SLOT_UNAVAILABLE");
            }
            return null;
        }).toList();

        try (ExecutorService pool = Executors.newFixedThreadPool(10)) {
            for (var result : pool.invokeAll(requests)) {
                result.get();
            }
        }
        assertThat(winners).hasValue(1);
    }
}
