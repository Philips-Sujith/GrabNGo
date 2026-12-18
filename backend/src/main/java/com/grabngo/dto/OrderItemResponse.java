package com.grabngo.dto;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long menuItemId,
        String dishName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {}
