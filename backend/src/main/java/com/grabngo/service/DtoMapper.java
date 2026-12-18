package com.grabngo.service;

import com.grabngo.dto.AuthDtos.UserProfileDto;
import com.grabngo.dto.StudentDtos.*;
import com.grabngo.entity.*;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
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
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getPhone(),
                user.getPhone(),
                user.getCreatedAt()
        );
    }

    public DishDto toDishDto(DailyMenuItem item) {
        return new DishDto(
                item.getDish().getId(),
                item.getDish().getId(),
                item.getId(),
                item.getDishName(),
                item.getDescription(),
                item.getPrice(),
                item.getImageUrl(),
                item.getCategory(),
                item.getAvailabilityStatus(),
                item.getRemainingQuantity(),
                item.isOrderable()
        );
    }

    public DishDto toDishDto(Dish dish) {
        boolean orderable = dish.getAvailability() != DishAvailability.FINISHED
                && dish.getAvailability() != DishAvailability.REMOVED;
        return new DishDto(
                dish.getId(),
                dish.getId(),
                null,
                dish.getName(),
                dish.getDescription(),
                dish.getPrice(),
                dish.getImageUrl(),
                dish.getCategory(),
                dish.getAvailability(),
                dish.getRemainingQuantity(),
                orderable
        );
    }

    public TimeSlotDto toTimeSlotDto(TimeSlot slot, LocalDate today, LocalTime now) {
        String label = slot.getStartTime().format(TIME_FMT) + "–" + slot.getEndTime().format(TIME_FMT);
        boolean isCurrent = slot.getSlotDate().equals(today)
                && !slot.getStartTime().isAfter(now)
                && slot.getEndTime().isAfter(now);
        boolean isExpired = slot.getSlotDate().isBefore(today)
                || (slot.getSlotDate().equals(today) && !slot.getEndTime().isAfter(now));

        String slotStatus;
        if (isExpired) {
            slotStatus = "EXPIRED";
        } else if (slot.isFull()) {
            slotStatus = "FULL";
        } else if (isCurrent) {
            slotStatus = "CURRENT";
        } else {
            slotStatus = "OPEN";
        }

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
                slot.isFull(),
                slotStatus,
                isCurrent
        );
    }

    public OrderDto toOrderDto(Order order) {
        TimeSlot slot = order.getTimeSlot();
        String slotLabel = order.getSlotLabel() != null
                ? order.getSlotLabel()
                : slot.getStartTime().format(TIME_FMT) + "–" + slot.getEndTime().format(TIME_FMT);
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
                order.getAdminStatus(),
                order.getStudentStatus(),
                toDisplayStatus(order.getStatus()),
                order.getPaymentStatus(),
                order.getRazorpayOrderId(),
                order.getTransactionReference(),
                order.getReservationExpiresAt(),
                order.getDeliveredAt(),
                order.getCancelledAt(),
                order.getCancellationReason(),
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
                suggestion.getStudent().getId(),
                suggestion.getStudent().getRegistrationNumber(),
                suggestion.getStudent().getName(),
                suggestion.getCategory(),
                suggestion.getCategory().getLabel(),
                suggestion.getRelatedDish() != null ? suggestion.getRelatedDish().getId() : null,
                suggestion.getRelatedDishName(),
                suggestion.getMessage(),
                suggestion.getMessage(),
                suggestion.getStatus(),
                suggestion.getAdminRemarks(),
                suggestion.getCreatedAt(),
                suggestion.getReviewedAt()
        );
    }
}
