package com.grabngo.repository;

import com.grabngo.entity.DailyOrderSequence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

public interface DailyOrderSequenceRepository extends JpaRepository<DailyOrderSequence, LocalDate> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM DailyOrderSequence d WHERE d.orderDate = :orderDate")
    Optional<DailyOrderSequence> findByOrderDateForUpdate(@Param("orderDate") LocalDate orderDate);
}
