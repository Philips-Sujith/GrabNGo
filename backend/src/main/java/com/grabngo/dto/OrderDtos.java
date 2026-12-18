package com.grabngo.dto;

import com.grabngo.entity.enums.AdminOrderStatus;
import com.grabngo.entity.enums.FoodCategory;
import com.grabngo.entity.enums.PaymentStatus;
import com.grabngo.entity.enums.StudentOrderStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public final class OrderDtos {
    private OrderDtos() {}

    public record OrderItemResponse(
            Long id,
            Long dishId,
            String dishName,
            FoodCategory category,
            BigDecimal unitPriceAtOrder,
            int quantity,
            BigDecimal lineTotal
    ) {}

    public record OrderResponse(
            Long id,
            String dailyOrderId,
            Long studentId,
            String studentName,
            String studentRegistrationNumber,
            Long timeSlotId,
            LocalDate orderDate,
            String slotLabel,
            LocalTime slotStartTime,
            LocalTime slotEndTime,
            BigDecimal totalAmount,
            PaymentStatus paymentStatus,
            AdminOrderStatus adminStatus,
            StudentOrderStatus studentStatus,
            String razorpayPaymentId,
            String transactionReference,
            LocalDateTime deliveredAt,
            LocalDateTime cancelledAt,
            String cancellationReason,
            LocalDateTime createdAt,
            List<OrderItemResponse> items
    ) {}

    public record CancelOrderRequest(String reason) {}

    public record PagedResponse<T>(
            List<T> content,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean last
    ) {}
}
