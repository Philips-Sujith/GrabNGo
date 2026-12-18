package com.grabngo.service;

import com.grabngo.dto.DashboardDtos.DashboardAnalyticsResponse;
import com.grabngo.dto.DashboardDtos.DishSalesBreakdownDto;
import com.grabngo.dto.DashboardDtos.HighestSellingDishDto;
import com.grabngo.dto.DashboardDtos.SlotSalesPointDto;
import com.grabngo.entity.CanteenOrder;
import com.grabngo.entity.enums.AdminOrderStatus;
import com.grabngo.entity.enums.PaymentStatus;
import com.grabngo.repository.CanteenOrderRepository;
import com.grabngo.repository.OrderItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final CanteenOrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final Clock canteenClock;

    public DashboardService(CanteenOrderRepository orderRepository,
                            OrderItemRepository orderItemRepository,
                            Clock canteenClock) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.canteenClock = canteenClock;
    }

    @Transactional(readOnly = true)
    public DashboardAnalyticsResponse getAnalyticsForDate(LocalDate requestedDate) {
        LocalDate targetDate = requestedDate != null ? requestedDate : LocalDate.now(canteenClock);

        List<CanteenOrder> dayOrders = orderRepository.findByOrderDate(targetDate);

        List<CanteenOrder> paidOrders = dayOrders.stream()
                .filter(o -> o.getPaymentStatus() == PaymentStatus.PAID)
                .toList();

        // Revenue = Sum of (quantity * actual order-time unit price) across successfully PAID orders
        BigDecimal totalRevenueToday = paidOrders.stream()
                .flatMap(o -> o.getItems().stream())
                .map(oi -> oi.getUnitPriceAtOrder().multiply(BigDecimal.valueOf(oi.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long totalOrdersToday = dayOrders.stream()
                .filter(o -> o.getPaymentStatus() == PaymentStatus.PAID
                        || o.getAdminStatus() == AdminOrderStatus.DELIVERED
                        || o.getAdminStatus() == AdminOrderStatus.CONFIRMED
                        || o.getAdminStatus() == AdminOrderStatus.NOT_DELIVERED)
                .count();

        long completedOrders = dayOrders.stream()
                .filter(o -> o.getAdminStatus() == AdminOrderStatus.DELIVERED)
                .count();

        long notDeliveredOrders = dayOrders.stream()
                .filter(o -> o.getAdminStatus() == AdminOrderStatus.NOT_DELIVERED)
                .count();

        long confirmedPendingOrders = dayOrders.stream()
                .filter(o -> o.getAdminStatus() == AdminOrderStatus.CONFIRMED)
                .count();

        long cancelledOrders = dayOrders.stream()
                .filter(o -> o.getAdminStatus() == AdminOrderStatus.CANCELLED)
                .count();

        List<Object[]> dishRows = orderItemRepository.findDailyDishSalesSummary(targetDate);

        List<DishSalesBreakdownDto> topDishes = dishRows.stream()
                .map(row -> new DishSalesBreakdownDto(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        row[3].toString(),
                        ((Number) row[4]).longValue(),
                        (BigDecimal) row[5]
                ))
                .toList();

        HighestSellingDishDto highestSellingDish = null;
        if (!dishRows.isEmpty()) {
            Object[] top = dishRows.get(0);
            highestSellingDish = new HighestSellingDishDto(
                    ((Number) top[0]).longValue(),
                    (String) top[1],
                    ((Number) top[4]).longValue(),
                    (BigDecimal) top[5],
                    (String) top[2],
                    top[3].toString()
            );
        }

        Map<String, SlotAggregate> slotMap = new LinkedHashMap<>();
        paidOrders.stream()
                .sorted(Comparator.comparing(o -> o.getTimeSlot().getStartTime()))
                .forEach(o -> {
                    String label = o.getTimeSlot().getStartTime().format(TIME_FMT)
                            + "–" + o.getTimeSlot().getEndTime().format(TIME_FMT);
                    SlotAggregate agg = slotMap.computeIfAbsent(label, k -> new SlotAggregate());
                    agg.count++;
                    BigDecimal orderRev = o.getItems().stream()
                            .map(oi -> oi.getUnitPriceAtOrder().multiply(BigDecimal.valueOf(oi.getQuantity())))
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    agg.revenue = agg.revenue.add(orderRev);
                });

        List<SlotSalesPointDto> slotSalesChart = slotMap.entrySet().stream()
                .map(e -> new SlotSalesPointDto(e.getKey(), e.getValue().count, e.getValue().revenue))
                .toList();

        return new DashboardAnalyticsResponse(
                targetDate,
                totalRevenueToday,
                highestSellingDish,
                totalOrdersToday,
                completedOrders,
                notDeliveredOrders,
                confirmedPendingOrders,
                cancelledOrders,
                slotSalesChart,
                topDishes
        );
    }

    private static class SlotAggregate {
        long count = 0;
        BigDecimal revenue = BigDecimal.ZERO;
    }
}
