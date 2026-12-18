package com.grabngo.dto;

import com.grabngo.entity.OrderDeliveryStatus;
import com.grabngo.entity.PaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderHistoryResponse(
        Long id,
        String orderNumber,
        LocalDateTime orderDate,
        String timeSlotLabel,
        BigDecimal totalAmount,
        PaymentStatus paymentStatus,
        OrderDeliveryStatus deliveryStatus,
        String deliveryStatusLabel,
        String transactionReference,
        List<OrderItemResponse> items
) {}
