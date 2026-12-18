package com.grabngo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class DashboardDtos {
    private DashboardDtos() {}

    public record HighestSellingDishDto(
            Long dishId,
            String dishName,
            long quantitySold,
            BigDecimal totalRevenue,
            String imageUrl,
            String category
    ) {}

    public record SlotSalesPointDto(
            String slotLabel,
            long ordersCount,
            BigDecimal revenue
    ) {}

    public record DishSalesBreakdownDto(
            Long dishId,
            String dishName,
            String category,
            long quantitySold,
            BigDecimal totalRevenue
    ) {}

    public record DashboardAnalyticsResponse(
            LocalDate date,
            BigDecimal totalRevenueToday,
            HighestSellingDishDto highestSellingDish,
            long totalOrdersToday,
            long completedOrders,
            long notDeliveredOrders,
            long confirmedPendingOrders,
            long cancelledOrders,
            List<SlotSalesPointDto> slotSalesChart,
            List<DishSalesBreakdownDto> topDishes
    ) {}
}
