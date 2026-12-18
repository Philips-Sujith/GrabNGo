package com.grabngo.dto;

import java.math.BigDecimal;
import java.util.List;

public record OrderAgainResponse(
        String sourceOrderNumber,
        List<OrderAgainItemDto> orderableItems,
        List<UnavailableOrderItemDto> unavailableItems,
        BigDecimal recalculatedTotal,
        String note
) {
    public record OrderAgainItemDto(
            Long menuItemId,
            String dishName,
            String category,
            BigDecimal currentPrice,
            int quantity,
            BigDecimal lineTotal,
            String imageUrl
    ) {}

    public record UnavailableOrderItemDto(
            Long menuItemId,
            String dishName,
            int requestedQuantity,
            String reason
    ) {}
}
