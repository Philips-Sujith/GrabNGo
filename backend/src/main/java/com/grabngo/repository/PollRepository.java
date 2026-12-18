package com.grabngo.repository;

import com.grabngo.entity.Poll;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PollRepository extends JpaRepository<Poll, Long> {
    List<Poll> findByActiveTrueOrderByIdDesc();
}
