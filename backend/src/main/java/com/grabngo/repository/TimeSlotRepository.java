package com.grabngo.repository;

import com.grabngo.entity.TimeSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long> {

    List<TimeSlot> findBySlotDateOrderByStartTimeAsc(LocalDate slotDate);

    Optional<TimeSlot> findBySlotDateAndStartTime(LocalDate slotDate, LocalTime startTime);

    @Query("SELECT t FROM TimeSlot t WHERE t.slotDate = :slotDate AND t.startTime <= :nowTime AND t.endTime > :nowTime")
    Optional<TimeSlot> findCurrentSlot(@Param("slotDate") LocalDate slotDate, @Param("nowTime") LocalTime nowTime);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE TimeSlot t SET t.enrolledCount = t.enrolledCount + 1 " +
           "WHERE t.id = :slotId AND t.active = true AND (t.enrolledCount + t.reservedCount) < t.maxCapacity")
    int incrementEnrolledCountIfAvailable(@Param("slotId") Long slotId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE TimeSlot t SET t.enrolledCount = CASE WHEN t.enrolledCount > 0 THEN t.enrolledCount - 1 ELSE 0 END WHERE t.id = :slotId")
    int decrementEnrolledCount(@Param("slotId") Long slotId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE TimeSlot t SET t.reservedCount = t.reservedCount + 1 " +
           "WHERE t.id = :slotId AND t.active = true AND (t.enrolledCount + t.reservedCount) < t.maxCapacity")
    int incrementReservedCountIfAvailable(@Param("slotId") Long slotId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE TimeSlot t SET " +
           "t.reservedCount = CASE WHEN t.reservedCount > 0 THEN t.reservedCount - 1 ELSE 0 END, " +
           "t.enrolledCount = t.enrolledCount + 1 " +
           "WHERE t.id = :slotId")
    int promoteReservedToEnrolled(@Param("slotId") Long slotId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE TimeSlot t SET t.reservedCount = CASE WHEN t.reservedCount > 0 THEN t.reservedCount - 1 ELSE 0 END WHERE t.id = :slotId")
    int decrementReservedCount(@Param("slotId") Long slotId);
}
