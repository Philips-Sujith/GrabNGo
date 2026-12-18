package com.grabngo.repository;

import com.grabngo.entity.TimeSlot;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long> {

    List<TimeSlot> findBySlotDateAndActiveTrueOrderByStartTimeAsc(LocalDate slotDate);

    List<TimeSlot> findBySlotDateOrderByStartTimeAsc(LocalDate slotDate);

    Optional<TimeSlot> findBySlotDateAndStartTime(LocalDate slotDate, LocalTime startTime);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM TimeSlot s WHERE s.id = :id")
    Optional<TimeSlot> findByIdForUpdate(@Param("id") Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE TimeSlot t SET t.enrolledCount = t.enrolledCount + 1 WHERE t.id = :slotId AND (t.enrolledCount + t.reservedCount) < t.maxCapacity")
    int incrementEnrolledCountIfAvailable(@Param("slotId") Long slotId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE TimeSlot t SET t.enrolledCount = CASE WHEN t.enrolledCount > 0 THEN t.enrolledCount - 1 ELSE 0 END WHERE t.id = :slotId")
    int decrementEnrolledCount(@Param("slotId") Long slotId);
}
