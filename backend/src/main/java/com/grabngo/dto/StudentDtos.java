package com.grabngo.dto;

import com.grabngo.entity.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public final class StudentDtos {

    private StudentDtos() {}

    public record DishDto(
            Long id,
            Long dishId,
            Long dailyMenuItemId,
            String name,
            String description,
            BigDecimal price,
            String imageUrl,
            DishCategory category,
            DishAvailability availability,
            Integer remainingQuantity,
            boolean orderable
    ) {}

    public record TimeSlotDto(
            Long id,
            LocalDate slotDate,
            LocalTime startTime,
            LocalTime endTime,
            String label,
            Integer maxCapacity,
            Integer enrolledCount,
            Integer reservedCount,
            Integer occupiedCount,
            Integer remainingCapacity,
            boolean full,
            String slotStatus,
            boolean currentSlot
    ) {}

    public record OrderItemRequest(
            @NotNull Long dishId,
            Long dailyMenuItemId,
            @NotNull @Min(1) Integer quantity
    ) {}

    public record CreateOrderRequest(
            @NotNull Long timeSlotId,
            @NotEmpty @Valid List<OrderItemRequest> items
    ) {}

    public record CartValidationRequest(
            @NotEmpty @Valid List<OrderItemRequest> items
    ) {}

    public record CartValidationItemDto(
            Long dishId,
            Long dailyMenuItemId,
            String dishName,
            BigDecimal currentPrice,
            Integer quantity,
            BigDecimal subtotal,
            DishAvailability availability,
            boolean purchasable,
            String warning
    ) {}

    public record CartValidationResponse(
            List<CartValidationItemDto> items,
            BigDecimal totalAmount,
            boolean validForCheckout,
            List<String> errors
    ) {}

    public record OrderItemDto(
            Long dishId,
            String dishName,
            BigDecimal unitPrice,
            Integer quantity,
            BigDecimal subtotal
    ) {}

    public record OrderDto(
            Long id,
            String orderNumber,
            LocalDate orderDate,
            String studentRegistrationNumber,
            Long timeSlotId,
            String timeSlotLabel,
            LocalTime slotStartTime,
            LocalTime slotEndTime,
            BigDecimal totalAmount,
            OrderStatus status,
            AdminOrderStatus adminStatus,
            StudentOrderStatus studentStatus,
            String displayStatus,
            PaymentStatus paymentStatus,
            String razorpayOrderId,
            String transactionReference,
            LocalDateTime reservationExpiresAt,
            LocalDateTime deliveredAt,
            LocalDateTime cancelledAt,
            String cancellationReason,
            LocalDateTime createdAt,
            List<OrderItemDto> items
    ) {}

    public record DashboardDto(
            AuthDtos.UserProfileDto student,
            OrderDto activeOrder,
            List<SuggestionDto> recentSuggestions
    ) {}

    public record OrderAgainItemDto(
            Long dishId,
            Long dailyMenuItemId,
            String dishName,
            BigDecimal currentPrice,
            Integer quantity,
            BigDecimal subtotal,
            String imageUrl,
            DishCategory category,
            DishAvailability availability,
            String reason
    ) {}

    public record OrderAgainResponse(
            String sourceOrderNumber,
            List<OrderAgainItemDto> orderableItems,
            List<OrderAgainItemDto> unavailableItems,
            BigDecimal recalculatedTotal,
            String note
    ) {}

    public record PollOptionDto(
            Long id,
            String dishName,
            String description,
            String imageUrl,
            Integer voteCount
    ) {}

    public record PollDto(
            Long id,
            String title,
            String description,
            boolean open,
            boolean showResultsAfterVote,
            LocalDateTime closesAt,
            boolean hasVoted,
            Long votedOptionId,
            Long winningOptionId,
            List<PollOptionDto> options
    ) {}

    public record VoteRequest(
            @NotNull Long optionId
    ) {}

    public record SuggestionRequest(
            @NotNull SuggestionCategory category,
            Long relatedDishId,
            @NotBlank String message
    ) {}

    public record SuggestionDto(
            Long id,
            Long studentId,
            String studentRegistrationNumber,
            String studentName,
            SuggestionCategory category,
            String categoryLabel,
            Long relatedDishId,
            String relatedDishName,
            String message,
            String description,
            SuggestionStatus status,
            String adminRemarks,
            LocalDateTime createdAt,
            LocalDateTime reviewedAt
    ) {}
}
