package com.grabngo.repository;

import com.grabngo.entity.Order;
import com.grabngo.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findFirstByStudentIdAndStatusInOrderByCreatedAtDesc(
            Long studentId, Collection<OrderStatus> statuses);

    Optional<Order> findFirstByStudentIdOrderByCreatedAtDesc(Long studentId);

    Optional<Order> findByIdAndStudentId(Long id, Long studentId);

    Optional<Order> findByOrderNumber(String orderNumber);

    Optional<Order> findByRazorpayOrderId(String razorpayOrderId);

    List<Order> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    @Query("SELECT o FROM Order o WHERE o.status = :status AND o.reservationExpiresAt IS NOT NULL AND o.reservationExpiresAt < :now")
    List<Order> findExpiredReservations(@Param("status") OrderStatus status, @Param("now") LocalDateTime now);

    @Query("SELECT o FROM Order o JOIN o.timeSlot s WHERE o.status = 'CONFIRMED' AND (s.slotDate < :today OR (s.slotDate = :today AND s.endTime < :nowTime))")
    List<Order> findExpiredConfirmedOrders(@Param("today") LocalDate today, @Param("nowTime") LocalTime nowTime);
}
