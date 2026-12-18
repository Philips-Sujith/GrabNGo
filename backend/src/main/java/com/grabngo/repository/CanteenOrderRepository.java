package com.grabngo.repository;

import com.grabngo.entity.CanteenOrder;
import com.grabngo.entity.enums.AdminOrderStatus;
import com.grabngo.entity.enums.PaymentStatus;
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

public interface CanteenOrderRepository extends JpaRepository<CanteenOrder, Long>, JpaSpecificationExecutor<CanteenOrder> {

    Optional<CanteenOrder> findByDailyOrderIdIgnoreCase(String dailyOrderId);

    Optional<CanteenOrder> findByIdAndStudentId(Long id, Long studentId);

    Optional<CanteenOrder> findFirstByStudentIdAndAdminStatusInOrderByCreatedAtDesc(
            Long studentId, Collection<AdminOrderStatus> statuses);

    List<CanteenOrder> findByTimeSlotIdOrderByCreatedAtDesc(Long timeSlotId);

    List<CanteenOrder> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    @Query("SELECT o FROM CanteenOrder o WHERE o.timeSlot.slotDate = :today " +
           "AND o.adminStatus <> com.grabngo.entity.enums.AdminOrderStatus.PENDING_PAYMENT " +
           "AND o.timeSlot.startTime <= :nowTime AND o.timeSlot.endTime > :nowTime " +
           "ORDER BY o.createdAt DESC")
    Page<CanteenOrder> findCurrentSlotOrders(@Param("today") LocalDate today,
                                             @Param("nowTime") LocalTime nowTime,
                                             Pageable pageable);

    @Query("SELECT o FROM CanteenOrder o WHERE o.adminStatus <> com.grabngo.entity.enums.AdminOrderStatus.PENDING_PAYMENT " +
           "AND ((o.timeSlot.slotDate < :today) " +
           "OR (o.timeSlot.slotDate = :today AND o.timeSlot.endTime <= :nowTime)) " +
           "ORDER BY o.timeSlot.slotDate DESC, o.timeSlot.startTime DESC, o.createdAt DESC")
    Page<CanteenOrder> findPreviousSlotOrders(@Param("today") LocalDate today,
                                              @Param("nowTime") LocalTime nowTime,
                                              Pageable pageable);

    @Query("SELECT o FROM CanteenOrder o WHERE o.adminStatus <> com.grabngo.entity.enums.AdminOrderStatus.PENDING_PAYMENT " +
           "AND ((o.timeSlot.slotDate > :today) " +
           "OR (o.timeSlot.slotDate = :today AND o.timeSlot.startTime > :nowTime)) " +
           "ORDER BY o.timeSlot.slotDate ASC, o.timeSlot.startTime ASC, o.createdAt DESC")
    Page<CanteenOrder> findUpcomingSlotOrders(@Param("today") LocalDate today,
                                              @Param("nowTime") LocalTime nowTime,
                                              Pageable pageable);

    @Query("SELECT o FROM CanteenOrder o WHERE o.adminStatus = com.grabngo.entity.enums.AdminOrderStatus.CONFIRMED " +
           "AND ((o.timeSlot.slotDate < :today) OR (o.timeSlot.slotDate = :today AND o.timeSlot.endTime <= :nowTime))")
    List<CanteenOrder> findExpiredUncollectedOrders(@Param("today") LocalDate today,
                                                    @Param("nowTime") LocalTime nowTime);

    @Query("SELECT o FROM CanteenOrder o WHERE o.adminStatus = com.grabngo.entity.enums.AdminOrderStatus.PENDING_PAYMENT " +
           "AND o.reservationExpiresAt IS NOT NULL AND o.reservationExpiresAt < :now")
    List<CanteenOrder> findExpiredPendingReservations(@Param("now") LocalDateTime now);

    @Query("SELECT o FROM CanteenOrder o WHERE o.adminStatus <> com.grabngo.entity.enums.AdminOrderStatus.PENDING_PAYMENT AND (" +
           "LOWER(o.dailyOrderId) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "OR LOWER(o.student.registrationNumber) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "OR LOWER(o.student.name) LIKE LOWER(CONCAT('%', :query, '%'))) " +
           "ORDER BY o.createdAt DESC")
    List<CanteenOrder> searchOrdersForVerification(@Param("query") String query);

    List<CanteenOrder> findByOrderDate(LocalDate orderDate);

    long countByOrderDateAndPaymentStatus(LocalDate orderDate, PaymentStatus paymentStatus);

    long countByOrderDateAndAdminStatus(LocalDate orderDate, AdminOrderStatus adminStatus);
}
