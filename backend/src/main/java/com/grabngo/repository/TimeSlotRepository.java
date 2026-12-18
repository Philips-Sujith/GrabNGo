package com.grabngo.repository;

import com.grabngo.entity.TimeSlot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long> {
    List<TimeSlot> findByActiveTrueOrderByStartTimeAsc();
}
