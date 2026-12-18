package com.grabngo.repository;

import com.grabngo.entity.Poll;
import com.grabngo.entity.enums.PollStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface PollRepository extends JpaRepository<Poll, Long> {
    List<Poll> findAllByOrderByCreatedAtDesc();
    List<Poll> findByStatusOrderByCreatedAtDesc(PollStatus status);
    List<Poll> findByStatusAndEndTimeBefore(PollStatus status, LocalDateTime now);
}
