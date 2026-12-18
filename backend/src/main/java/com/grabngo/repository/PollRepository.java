package com.grabngo.repository;

import com.grabngo.entity.Poll;
import com.grabngo.entity.PollStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface PollRepository extends JpaRepository<Poll, Long> {
    List<Poll> findByActiveTrueOrderByIdDesc();
    List<Poll> findAllByOrderByCreatedAtDesc();
    List<Poll> findByStatusOrderByCreatedAtDesc(PollStatus status);
    List<Poll> findByStatusAndClosesAtBefore(PollStatus status, LocalDateTime now);
}
