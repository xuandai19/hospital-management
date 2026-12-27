package vn.hospital.appointment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import vn.hospital.common.error.BusinessException;

class AppointmentTest {
    private final SlotInfo slot = new SlotInfo(10L, 2L, Instant.parse("2030-01-01T01:00:00Z"), Instant.parse("2030-01-01T01:30:00Z"));

    private Appointment pending() {
        return new Appointment(1L, slot, "ref", null);
    }

    @Test
    void confirmAndCancelAreIdempotent() {
        Appointment a = pending();
        assertThat(a.confirm()).isTrue();
        assertThat(a.confirm()).isFalse();
        assertThat(a.cancel()).isTrue();
        assertThat(a.cancel()).isFalse();
    }

    @Test
    void cancelledAppointmentCannotChange() {
        Appointment a = pending();
        a.cancel();
        assertThatThrownBy(a::confirm).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> a.reschedule(slot, "ref2")).isInstanceOf(BusinessException.class);
    }

    @Test
    void rescheduleRequiresNewConfirmation() {
        Appointment a = pending();
        a.confirm();
        a.reschedule(new SlotInfo(11L, 2L, slot.startTime().plusSeconds(1800), slot.endTime().plusSeconds(1800)), "ref2");
        assertThat(a.getStatus()).isEqualTo(Appointment.Status.PENDING);
        assertThat(a.getSlotId()).isEqualTo(11L);
    }

    @Test
    void onlyConfirmedAppointmentCanComplete() {
        Appointment a = pending();
        assertThat(a.complete()).isFalse();
        a.confirm();
        assertThat(a.complete()).isTrue();
    }
}
