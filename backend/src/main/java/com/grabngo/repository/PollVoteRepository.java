package com.grabngo.repository;

import com.grabngo.entity.PollVote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PollVoteRepository extends JpaRepository<PollVote, Long> {
    boolean existsByPollIdAndStudentId(Long pollId, Long studentId);
    Optional<PollVote> findByPollIdAndStudentId(Long pollId, Long studentId);
    long countByPollId(Long pollId);
}
