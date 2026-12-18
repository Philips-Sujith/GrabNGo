package com.grabngo.repository;

import com.grabngo.entity.DailyOrderSequence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.Optional;

public interface DailyOrderSequenceRepository extends JpaRepository<DailyOrderSequence, LocalDate> {

    @Modifying
    @Query(value = "INSERT IGNORE INTO daily_order_sequences (seq_date, last_number) VALUES (:seqDate, 0)", nativeQuery = true)
    void initSequenceRowIfAbsent(@Param("seqDate") LocalDate seqDate);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM DailyOrderSequence d WHERE d.seqDate = :seqDate")
    Optional<DailyOrderSequence> findBySeqDateForUpdate(@Param("seqDate") LocalDate seqDate);
}
