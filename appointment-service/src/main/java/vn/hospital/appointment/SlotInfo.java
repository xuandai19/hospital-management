package vn.hospital.appointment;

import java.time.Instant;

public record SlotInfo(Long id, Long doctorId, Instant startTime, Instant endTime) {
}
