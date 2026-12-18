package com.grabngo.repository;

import com.grabngo.entity.Order;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = {"items", "items.menuItem", "timeSlot"})
    List<Order> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    @EntityGraph(attributePaths = {"items", "items.menuItem", "timeSlot"})
    Optional<Order> findByIdAndStudentId(Long id, Long studentId);
}
