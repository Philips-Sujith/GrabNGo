package com.grabngo.repository;

import com.grabngo.entity.Vote;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface VoteRepository extends JpaRepository<Vote, Long> {
    boolean existsByPollIdAndStudentId(Long pollId, Long studentId);
    Optional<Vote> findByPollIdAndStudentId(Long pollId, Long studentId);
    long countByPollId(Long pollId);
}
