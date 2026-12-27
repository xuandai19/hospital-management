package vn.hospital.doctor;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import vn.hospital.common.error.BusinessException;

class SlotServiceTest {
    private final ScheduleSlotRepository slots = mock(ScheduleSlotRepository.class);
    private final DoctorRepository doctors = mock(DoctorRepository.class);
    private final SlotService service = new SlotService(slots, doctors);
    private final Instant start = Instant.now().plus(1, ChronoUnit.DAYS);

    private ScheduleSlot heldBy(String ref) {
        ScheduleSlot slot = mock(ScheduleSlot.class);
        when(slot.getHolderRef()).thenReturn(ref);
        return slot;
    }

    @Test
    void retryWithSameHolderRefSucceeds() {
        ScheduleSlot held = heldBy("ref-1");
        when(slots.hold(anyLong(), anyString(), any())).thenReturn(0);
        when(slots.findById(1L)).thenReturn(Optional.of(held));

        assertThatCode(() -> service.hold(1L, "ref-1")).doesNotThrowAnyException();
    }

    @Test
    void anotherHolderGetsConflict() {
        ScheduleSlot held = heldBy("ref-1");
        when(slots.hold(anyLong(), anyString(), any())).thenReturn(0);
        when(slots.findById(1L)).thenReturn(Optional.of(held));

        assertThatThrownBy(() -> service.hold(1L, "ref-2")).isInstanceOf(BusinessException.class);
    }

    @Test
    void rejectsOverlappingSlot() {
        Doctor doctor = mock(Doctor.class);
        when(doctors.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(doctor));
        when(slots.overlaps(anyLong(), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.create(1L, new Dtos.SlotRequest(start, start.plusSeconds(1800))))
                .isInstanceOf(BusinessException.class);
        verify(slots, never()).save(any());
    }
}
