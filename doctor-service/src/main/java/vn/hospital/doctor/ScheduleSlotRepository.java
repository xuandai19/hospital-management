package vn.hospital.doctor;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ScheduleSlotRepository extends JpaRepository<ScheduleSlot, Long> {

    List<ScheduleSlot> findByDoctorIdAndStartTimeBetweenOrderByStartTime(Long doctorId, Instant from, Instant to);

    @Query("select count(s) > 0 from ScheduleSlot s where s.doctorId = :doctorId and s.startTime < :end and s.endTime > :start")
    boolean overlaps(@Param("doctorId") Long doctorId, @Param("start") Instant start, @Param("end") Instant end);

    /** Giữ slot bằng một câu UPDATE có điều kiện: hai yêu cầu đồng thời chỉ một yêu cầu thành công. */
    @Modifying(clearAutomatically = true)
    @Query("update ScheduleSlot s set s.status = vn.hospital.doctor.ScheduleSlot.Status.BOOKED, s.holderRef = :ref "
            + "where s.id = :id and s.status = vn.hospital.doctor.ScheduleSlot.Status.AVAILABLE and s.startTime > :now")
    int hold(@Param("id") Long id, @Param("ref") String ref, @Param("now") Instant now);

    @Modifying(clearAutomatically = true)
    @Query("update ScheduleSlot s set s.status = vn.hospital.doctor.ScheduleSlot.Status.AVAILABLE, s.holderRef = null "
            + "where s.id = :id and s.holderRef = :ref")
    int release(@Param("id") Long id, @Param("ref") String ref);
}
