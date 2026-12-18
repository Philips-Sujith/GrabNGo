package com.grabngo.repository;

import com.grabngo.entity.Suggestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SuggestionRepository extends JpaRepository<Suggestion, Long> {
    List<Suggestion> findByStudentIdOrderByCreatedAtDesc(Long studentId);
    List<Suggestion> findAllByOrderByCreatedAtDesc();
}
