package com.grabngo.dto;

import java.math.BigDecimal;

public record MenuItemSummaryDto(
        Long id,
        String name,
        String category,
        BigDecimal price,
        boolean available
) {}
