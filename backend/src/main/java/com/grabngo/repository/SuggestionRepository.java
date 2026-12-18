package com.grabngo.repository;

import com.grabngo.entity.Suggestion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SuggestionRepository extends JpaRepository<Suggestion, Long> {

    @EntityGraph(attributePaths = {"relatedDish"})
    List<Suggestion> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    @EntityGraph(attributePaths = {"student", "relatedDish"})
    List<Suggestion> findAllByOrderByCreatedAtDesc();
}
