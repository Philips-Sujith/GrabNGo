package com.grabngo.dto;

import com.grabngo.entity.enums.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public final class StudentDtos {

    private StudentDtos() {}

    public record DishDto(
            Long id,
            Long dailyMenuItemId,
            String name,
            String description,
            BigDecimal price,
            String imageUrl,
            FoodCategory category,
            MenuAvailabilityStatus availability,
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
            String slotStatus
    ) {}

    public record OrderItemInput(
            Long dishId,
            Long dailyMenuItemId,
            @NotNull @Min(1) Integer quantity
    ) {}

    public record CreateStudentOrderRequest(
            @NotNull Long timeSlotId,
            @NotEmpty @Valid List<OrderItemInput> items,
            String razorpayPaymentId,
            String razorpayOrderId
    ) {}

    public record CartValidationRequest(
            @NotEmpty @Valid List<OrderItemInput> items
    ) {}

    public record CartValidationItemDto(
            Long dishId,
            Long dailyMenuItemId,
            String dishName,
            BigDecimal currentPrice,
            Integer quantity,
            BigDecimal subtotal,
            MenuAvailabilityStatus availability,
            boolean purchasable,
            String warning
    ) {}

    public record CartValidationResponse(
            List<CartValidationItemDto> items,
            BigDecimal totalAmount,
            boolean validForCheckout,
            List<String> errors
    ) {}

    public record StudentOrderItemDto(
            Long dishId,
            Long dailyMenuItemId,
            String dishName,
            FoodCategory category,
            BigDecimal unitPrice,
            Integer quantity,
            BigDecimal subtotal
    ) {}

    public record StudentOrderDto(
            Long id,
            String orderNumber,
            String orderTokenId,
            LocalDate orderDate,
            String studentRegistrationNumber,
            Long timeSlotId,
            String timeSlotLabel,
            LocalTime slotStartTime,
            LocalTime slotEndTime,
            BigDecimal totalAmount,
            AdminOrderStatus status,
            AdminOrderStatus adminStatus,
            StudentOrderStatus studentStatus,
            String displayStatus,
            PaymentStatus paymentStatus,
            String razorpayOrderId,
            String razorpayPaymentId,
            String transactionReference,
            LocalDateTime reservationExpiresAt,
            LocalDateTime createdAt,
            LocalDateTime deliveredAt,
            List<StudentOrderItemDto> items
    ) {}

    public record OrderAgainItemDto(
            Long dishId,
            Long dailyMenuItemId,
            String dishName,
            FoodCategory category,
            BigDecimal currentPrice,
            MenuAvailabilityStatus availability,
            int quantity,
            BigDecimal lineTotal,
            String imageUrl
    ) {}

    public record UnavailableOrderItemDto(
            Long dishId,
            String dishName,
            int requestedQuantity,
            String reason
    ) {}

    public record OrderAgainResponse(
            String sourceOrderNumber,
            List<OrderAgainItemDto> orderableItems,
            List<UnavailableOrderItemDto> unavailableItems,
            BigDecimal recalculatedTotal,
            String note
    ) {}

    public record StudentProfileResponse(
            Long id,
            String registrationNumber,
            String fullName,
            String name,
            String email,
            String mobileNumber,
            String role,
            LocalDateTime createdAt
    ) {}

    public record StudentProfileUpdateRequest(
            @jakarta.validation.constraints.NotBlank(message = "Full name is required")
            @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
            String fullName,

            @jakarta.validation.constraints.NotBlank(message = "Mobile number is required")
            @Pattern(regexp = "^[0-9]{10}$", message = "Mobile number must be a valid 10-digit number")
            String mobileNumber,

            String email,
            String currentPassword,
            String newPassword,
            String confirmNewPassword
    ) {}

    public record StudentPollOptionDto(
            Long id,
            String dishName,
            String description,
            String imageUrl,
            long voteCount,
            double percentage,
            boolean winner
    ) {}

    public record StudentPollDto(
            Long id,
            String title,
            String description,
            boolean open,
            boolean showResultsAfterVote,
            LocalDateTime closesAt,
            boolean hasVoted,
            Long votedOptionId,
            Long winningOptionId,
            List<StudentPollOptionDto> options
    ) {}

    public record VoteRequest(
            @NotNull Long optionId
    ) {}

    public record SuggestionCreateRequest(
            @NotNull(message = "Please select a suggestion or complaint category")
            SuggestionCategory category,
            Long relatedDishId,
            String description,
            String message
    ) {}

    public record SuggestionResponse(
            Long id,
            SuggestionCategory category,
            String categoryLabel,
            Long relatedDishId,
            String relatedDishName,
            String description,
            String message,
            SuggestionStatus status,
            String adminRemarks,
            LocalDateTime createdAt,
            LocalDateTime reviewedAt
    ) {}

    public record UpdateSuggestionStatusRequest(
            @NotNull SuggestionStatus status,
            String adminRemarks
    ) {}

    public record DashboardDto(
            StudentProfileResponse student,
            StudentOrderDto activeOrder,
            List<SuggestionResponse> recentSuggestions
    ) {}
}
