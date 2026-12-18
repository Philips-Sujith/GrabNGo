package com.grabngo.repository;

import com.grabngo.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    @Query("SELECT oi.dish.id, oi.dishNameSnapshot, oi.dish.imageUrl, oi.categorySnapshot, " +
           "SUM(oi.quantity), SUM(oi.quantity * oi.unitPriceAtOrder) " +
           "FROM OrderItem oi " +
           "WHERE oi.order.orderDate = :orderDate " +
           "AND oi.order.paymentStatus = com.grabngo.entity.enums.PaymentStatus.PAID " +
           "GROUP BY oi.dish.id, oi.dishNameSnapshot, oi.dish.imageUrl, oi.categorySnapshot " +
           "ORDER BY SUM(oi.quantity) DESC, SUM(oi.quantity * oi.unitPriceAtOrder) DESC")
    List<Object[]> findDailyDishSalesSummary(@Param("orderDate") LocalDate orderDate);
}
