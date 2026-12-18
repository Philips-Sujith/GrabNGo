package com.grabngo.service;

import com.grabngo.dto.AuthDtos.UserProfileDto;
import com.grabngo.dto.StudentDtos.*;
import com.grabngo.entity.*;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class DtoMapper {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    public UserProfileDto toUserProfile(User user) {
        return new UserProfileDto(
                user.getId(),
                user.getRegistrationNumber(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getPhone()
        );
    }

    public DishDto toDishDto(Dish dish) {
        return new DishDto(
                dish.getId(),
                dish.getName(),
                dish.getDescription(),
                dish.getPrice(),
                dish.getImageUrl(),
                dish.getCategory(),
                dish.getAvailability(),
                dish.getRemainingQuantity()
        );
    }

    public TimeSlotDto toTimeSlotDto(TimeSlot slot) {
        String label = slot.getStartTime().format(TIME_FMT) + "–" + slot.getEndTime().format(TIME_FMT);
        return new TimeSlotDto(
                slot.getId(),
                slot.getSlotDate(),
                slot.getStartTime(),
                slot.getEndTime(),
                label,
                slot.getMaxCapacity(),
                slot.getEnrolledCount(),
                slot.getReservedCount(),
                slot.getOccupiedCount(),
                slot.getRemainingCapacity(),
                slot.isFull()
        );
    }

    public OrderDto toOrderDto(Order order) {
        TimeSlot slot = order.getTimeSlot();
        String slotLabel = slot.getStartTime().format(TIME_FMT) + "–" + slot.getEndTime().format(TIME_FMT);
        List<OrderItemDto> items = order.getItems().stream()
                .map(i -> new OrderItemDto(
                        i.getDish().getId(),
                        i.getDishName(),
                        i.getUnitPrice(),
                        i.getQuantity(),
                        i.getSubtotal()
                ))
                .toList();

        return new OrderDto(
                order.getId(),
                order.getOrderNumber(),
                order.getOrderDate(),
                order.getStudent().getRegistrationNumber(),
                slot.getId(),
                slotLabel,
                slot.getStartTime(),
                slot.getEndTime(),
                order.getTotalAmount(),
                order.getStatus(),
                toDisplayStatus(order.getStatus()),
                order.getPaymentStatus(),
                order.getRazorpayOrderId(),
                order.getReservationExpiresAt(),
                order.getCreatedAt(),
                items
        );
    }

    public String toDisplayStatus(OrderStatus status) {
        return switch (status) {
            case PENDING_PAYMENT -> "Pending Payment";
            case CONFIRMED -> "Order Confirmed";
            case DELIVERED -> "Received";
            case NOT_DELIVERED -> "Not Delivered";
            case CANCELLED -> "Cancelled";
        };
    }

    public SuggestionDto toSuggestionDto(Suggestion suggestion) {
        return new SuggestionDto(
                suggestion.getId(),
                suggestion.getCategory(),
                suggestion.getMessage(),
                suggestion.getStatus(),
                suggestion.getCreatedAt()
        );
    }
}
