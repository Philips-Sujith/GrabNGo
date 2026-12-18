package com.grabngo.service;

import com.grabngo.dto.OrderAgainResponse;
import com.grabngo.dto.OrderHistoryResponse;
import com.grabngo.dto.OrderItemResponse;
import com.grabngo.entity.MenuItem;
import com.grabngo.entity.Order;
import com.grabngo.entity.OrderItem;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.MenuItemRepository;
import com.grabngo.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class StudentOrderService {

    private final OrderRepository orderRepository;
    private final MenuItemRepository menuItemRepository;

    public StudentOrderService(OrderRepository orderRepository, MenuItemRepository menuItemRepository) {
        this.orderRepository = orderRepository;
        this.menuItemRepository = menuItemRepository;
    }

    @Transactional(readOnly = true)
    public List<OrderHistoryResponse> getOrderHistory(Long studentId) {
        return orderRepository.findByStudentIdOrderByCreatedAtDesc(studentId)
                .stream()
                .map(this::toOrderHistoryResponse)
                .toList();
    }

    /**
     * Prepares a fresh cart payload from a historical order belonging to the authenticated student.
     * Uses current menu prices and availability, and never reuses old order ID, transaction ID, or slot.
     */
    @Transactional(readOnly = true)
    public OrderAgainResponse prepareOrderAgain(Long studentId, Long orderId) {
        Order order = orderRepository.findByIdAndStudentId(orderId, studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found for your account."));

        List<OrderAgainResponse.OrderAgainItemDto> orderableItems = new ArrayList<>();
        List<OrderAgainResponse.UnavailableOrderItemDto> unavailableItems = new ArrayList<>();
        BigDecimal recalculatedTotal = BigDecimal.ZERO;

        for (OrderItem oldItem : order.getItems()) {
            MenuItem currentMenuItem = oldItem.getMenuItem() != null
                    ? menuItemRepository.findById(oldItem.getMenuItem().getId()).orElse(null)
                    : null;

            if (currentMenuItem == null) {
                unavailableItems.add(new OrderAgainResponse.UnavailableOrderItemDto(
                        null,
                        oldItem.getDishNameSnapshot(),
                        oldItem.getQuantity(),
                        "Removed from current menu"
                ));
                continue;
            }

            if (!currentMenuItem.isAvailable()) {
                unavailableItems.add(new OrderAgainResponse.UnavailableOrderItemDto(
                        currentMenuItem.getId(),
                        currentMenuItem.getName(),
                        oldItem.getQuantity(),
                        "Currently unavailable"
                ));
                continue;
            }

            BigDecimal currentPrice = currentMenuItem.getPrice();
            BigDecimal lineTotal = currentPrice.multiply(BigDecimal.valueOf(oldItem.getQuantity()));
            recalculatedTotal = recalculatedTotal.add(lineTotal);

            orderableItems.add(new OrderAgainResponse.OrderAgainItemDto(
                    currentMenuItem.getId(),
                    currentMenuItem.getName(),
                    currentMenuItem.getCategory(),
                    currentPrice,
                    oldItem.getQuantity(),
                    lineTotal,
                    currentMenuItem.getImageUrl()
            ));
        }

        String note = unavailableItems.isEmpty()
                ? "All items are available at current menu prices. Select a new time slot and complete payment."
                : "Some items from your previous order are unavailable and were excluded. Select a new time slot and complete payment for the available items.";

        return new OrderAgainResponse(
                order.getOrderNumber(),
                orderableItems,
                unavailableItems,
                recalculatedTotal,
                note
        );
    }

    private OrderHistoryResponse toOrderHistoryResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getMenuItem() != null ? item.getMenuItem().getId() : null,
                        item.getDishNameSnapshot(),
                        item.getQuantity(),
                        item.getUnitPriceSnapshot(),
                        item.getLineTotal()
                ))
                .toList();

        return new OrderHistoryResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getCreatedAt(),
                order.getSlotLabel(),
                order.getTotalAmount(),
                order.getPaymentStatus(),
                order.getDeliveryStatus(),
                order.getDeliveryStatus().getDisplayLabel(),
                order.getTransactionReference(),
                itemResponses
        );
    }
}
