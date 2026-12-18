package com.grabngo.service;

import com.grabngo.dto.AdminDtos.*;
import com.grabngo.entity.*;
import com.grabngo.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class DashboardService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final OrderRepository orderRepository;
    private final Clock canteenClock;

    public DashboardService(OrderRepository orderRepository, Clock canteenClock) {
        this.orderRepository = orderRepository;
        this.canteenClock = canteenClock;
    }

    @Transactional(readOnly = true)
    public DashboardAnalyticsResponse getAnalyticsForDate(LocalDate requestedDate) {
        LocalDate targetDate = requestedDate != null ? requestedDate : LocalDate.now(canteenClock);
        List<Order> dayOrders = orderRepository.findByOrderDate(targetDate);

        long totalOrdersToday = dayOrders.stream()
                .filter(o -> o.getStatus() != OrderStatus.PENDING_PAYMENT)
                .count();
        long completedOrders = dayOrders.stream().filter(o -> o.getStatus() == OrderStatus.DELIVERED).count();
        long notDeliveredOrders = dayOrders.stream().filter(o -> o.getStatus() == OrderStatus.NOT_DELIVERED).count();
        long confirmedPendingOrders = dayOrders.stream().filter(o -> o.getStatus() == OrderStatus.CONFIRMED).count();
        long cancelledOrders = dayOrders.stream().filter(o -> o.getStatus() == OrderStatus.CANCELLED).count();

        List<Order> paidOrders = dayOrders.stream()
                .filter(o -> o.getPaymentStatus() == PaymentStatus.PAID && o.getAdminStatus() != AdminOrderStatus.CANCELLED)
                .toList();

        BigDecimal totalRevenueToday = paidOrders.stream()
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<Long, DishSalesAggregate> dishAgg = new LinkedHashMap<>();
        for (Order o : paidOrders) {
            for (OrderItem oi : o.getItems()) {
                Dish dish = oi.getDish();
                DishSalesAggregate agg = dishAgg.computeIfAbsent(dish.getId(), k ->
                        new DishSalesAggregate(dish.getId(), oi.getDishName(), dish.getImageUrl(), dish.getCategory().name()));
                agg.quantitySold += oi.getQuantity();
                agg.revenue = agg.revenue.add(oi.getSubtotal());
            }
        }

        List<DishSalesBreakdownDto> topDishes = dishAgg.values().stream()
                .sorted(Comparator.comparingLong((DishSalesAggregate a) -> a.quantitySold).reversed()
                        .thenComparing(Comparator.comparing((DishSalesAggregate a) -> a.revenue).reversed()))
                .map(a -> new DishSalesBreakdownDto(a.dishId, a.dishName, a.category, a.quantitySold, a.revenue))
                .toList();

        HighestSellingDishDto highestSellingDish = dishAgg.values().stream()
                .max(Comparator.comparingLong((DishSalesAggregate a) -> a.quantitySold)
                        .thenComparing(a -> a.revenue))
                .map(a -> new HighestSellingDishDto(a.dishId, a.dishName, a.quantitySold, a.revenue, a.imageUrl, a.category))
                .orElse(null);

        Map<String, SlotAggregate> slotMap = new LinkedHashMap<>();
        paidOrders.stream()
                .sorted(Comparator.comparing(o -> o.getTimeSlot().getStartTime()))
                .forEach(o -> {
                    String label = o.getTimeSlot().getStartTime().format(TIME_FMT)
                            + "–" + o.getTimeSlot().getEndTime().format(TIME_FMT);
                    SlotAggregate agg = slotMap.computeIfAbsent(label, k -> new SlotAggregate());
                    agg.count++;
                    agg.revenue = agg.revenue.add(o.getTotalAmount());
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

    private static class DishSalesAggregate {
        final Long dishId;
        final String dishName;
        final String imageUrl;
        final String category;
        long quantitySold = 0;
        BigDecimal revenue = BigDecimal.ZERO;

        DishSalesAggregate(Long dishId, String dishName, String imageUrl, String category) {
            this.dishId = dishId;
            this.dishName = dishName;
            this.imageUrl = imageUrl;
            this.category = category;
        }
    }

    private static class SlotAggregate {
        long count = 0;
        BigDecimal revenue = BigDecimal.ZERO;
    }
}
