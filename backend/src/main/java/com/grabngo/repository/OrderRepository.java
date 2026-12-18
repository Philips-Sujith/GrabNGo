package com.grabngo.repository;

import com.grabngo.entity.AdminOrderStatus;
import com.grabngo.entity.Order;
import com.grabngo.entity.OrderStatus;
import com.grabngo.entity.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    Optional<Order> findFirstByStudentIdAndStatusInOrderByCreatedAtDesc(
            Long studentId, Collection<OrderStatus> statuses);

    Optional<Order> findByIdAndStudentId(Long id, Long studentId);

    Optional<Order> findByOrderNumber(String orderNumber);

    Optional<Order> findByOrderNumberIgnoreCase(String orderNumber);

    Optional<Order> findByRazorpayOrderId(String razorpayOrderId);

    List<Order> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    List<Order> findByTimeSlotIdOrderByCreatedAtDesc(Long timeSlotId);

    @Query("SELECT COUNT(o) FROM Order o WHERE o.timeSlot.id = :slotId " +
           "AND o.status IN ('CONFIRMED', 'DELIVERED', 'NOT_DELIVERED')")
    long countActiveEnrolledBySlotId(@Param("slotId") Long slotId);

    @Query("SELECT COUNT(o) FROM Order o WHERE o.timeSlot.id = :slotId " +
           "AND o.status = 'PENDING_PAYMENT' " +
           "AND (o.reservationExpiresAt IS NULL OR o.reservationExpiresAt > :now)")
    long countActiveReservedBySlotId(@Param("slotId") Long slotId, @Param("now") LocalDateTime now);

    @Query("SELECT o FROM Order o WHERE o.timeSlot.id = :slotId " +
           "AND (o.status IN ('CONFIRMED', 'DELIVERED', 'NOT_DELIVERED') " +
           "OR (o.status = 'PENDING_PAYMENT' AND (o.reservationExpiresAt IS NULL OR o.reservationExpiresAt > :now))) " +
           "ORDER BY o.createdAt DESC")
    List<Order> findActiveOrdersBySlotId(@Param("slotId") Long slotId, @Param("now") LocalDateTime now);

    List<Order> findByOrderDate(LocalDate orderDate);

    long countByOrderDateAndPaymentStatus(LocalDate orderDate, PaymentStatus paymentStatus);

    long countByOrderDateAndAdminStatus(LocalDate orderDate, AdminOrderStatus adminStatus);

    @Query("SELECT o FROM Order o WHERE o.status = :status AND o.reservationExpiresAt IS NOT NULL AND o.reservationExpiresAt < :now")
    List<Order> findExpiredReservations(@Param("status") OrderStatus status, @Param("now") LocalDateTime now);

    @Query("SELECT o FROM Order o JOIN o.timeSlot s WHERE o.status = 'CONFIRMED' AND (s.slotDate < :today OR (s.slotDate = :today AND s.endTime <= :nowTime))")
    List<Order> findExpiredConfirmedOrders(@Param("today") LocalDate today, @Param("nowTime") LocalTime nowTime);

    @Query("SELECT o FROM Order o WHERE o.timeSlot.slotDate = :today " +
           "AND o.timeSlot.startTime <= :nowTime AND o.timeSlot.endTime > :nowTime " +
           "AND (o.status IN ('CONFIRMED', 'DELIVERED', 'NOT_DELIVERED') " +
           "OR (o.status = 'PENDING_PAYMENT' AND (o.reservationExpiresAt IS NULL OR o.reservationExpiresAt > :now))) " +
           "ORDER BY o.createdAt DESC")
    Page<Order> findCurrentSlotOrders(@Param("today") LocalDate today,
                                      @Param("nowTime") LocalTime nowTime,
                                      @Param("now") LocalDateTime now,
                                      Pageable pageable);

    @Query("SELECT o FROM Order o WHERE ((o.timeSlot.slotDate < :today) " +
           "OR (o.timeSlot.slotDate = :today AND o.timeSlot.endTime <= :nowTime)) " +
           "AND o.status IN ('CONFIRMED', 'DELIVERED', 'NOT_DELIVERED') " +
           "ORDER BY o.timeSlot.slotDate DESC, o.timeSlot.startTime DESC, o.createdAt DESC")
    Page<Order> findPreviousSlotOrders(@Param("today") LocalDate today,
                                       @Param("nowTime") LocalTime nowTime,
                                       Pageable pageable);

    @Query("SELECT o FROM Order o WHERE ((o.timeSlot.slotDate > :today) " +
           "OR (o.timeSlot.slotDate = :today AND o.timeSlot.startTime > :nowTime)) " +
           "AND (o.status IN ('CONFIRMED', 'DELIVERED', 'NOT_DELIVERED') " +
           "OR (o.status = 'PENDING_PAYMENT' AND (o.reservationExpiresAt IS NULL OR o.reservationExpiresAt > :now))) " +
           "ORDER BY o.timeSlot.slotDate ASC, o.timeSlot.startTime ASC, o.createdAt DESC")
    Page<Order> findUpcomingSlotOrders(@Param("today") LocalDate today,
                                       @Param("nowTime") LocalTime nowTime,
                                       @Param("now") LocalDateTime now,
                                       Pageable pageable);

    @Query("SELECT o FROM Order o WHERE " +
           "LOWER(o.orderNumber) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "OR LOWER(o.student.registrationNumber) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "OR LOWER(o.student.name) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "ORDER BY o.createdAt DESC")
    List<Order> searchOrdersForVerification(@Param("query") String query);
}
