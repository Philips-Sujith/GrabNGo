package com.grabngo.dto;

import com.grabngo.entity.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public final class AdminDtos {

    private AdminDtos() {}

    // Dashboard Analytics
    public record SlotSalesPointDto(String slotLabel, long orderCount, BigDecimal revenue) {}
    public record DishSalesBreakdownDto(Long dishId, String dishName, String category, long quantitySold, BigDecimal revenue) {}
    public record HighestSellingDishDto(Long dishId, String dishName, long quantitySold, BigDecimal revenue, String imageUrl, String category) {}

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

    // Menu Management
    public record CreateMenuItemRequest(
            @NotBlank(message = "Dish name is required") @Size(max = 150) String dishName,
            @Size(max = 600) String description,
            @NotNull(message = "Price is required") @DecimalMin("0.01") BigDecimal price,
            @NotNull(message = "Category is required") DishCategory category,
            @Min(0) int initialQuantity,
            @Size(max = 1000) String imageUrl
    ) {}

    public record UpdateMenuItemRequest(
            @NotBlank(message = "Dish name is required") @Size(max = 150) String dishName,
            @Size(max = 600) String description,
            @NotNull(message = "Price is required") @DecimalMin("0.01") BigDecimal price,
            @NotNull(message = "Category is required") DishCategory category,
            @Min(0) int remainingQuantity,
            DishAvailability availabilityStatus,
            @Size(max = 1000) String imageUrl
    ) {}

    public record UpdateAvailabilityRequest(@NotNull DishAvailability status) {}

    public record MenuItemResponse(
            Long id,
            Long dishId,
            LocalDate menuDate,
            String dishName,
            String description,
            BigDecimal price,
            DishCategory category,
            String imageUrl,
            DishAvailability availabilityStatus,
            int remainingQuantity,
            boolean orderable,
            LocalDateTime updatedAt
    ) {}

    // Orders
    public record AdminOrderItemResponse(
            Long id,
            Long dishId,
            String dishName,
            String category,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal unitPriceAtOrder,
            BigDecimal lineTotal
    ) {}
    public record AdminOrderResponse(
            Long id,
            String dailyOrderId,
            String orderTokenId,
            String studentRegistrationNumber,
            String studentName,
            String studentMobile,
            Long timeSlotId,
            String slotLabel,
            LocalDate orderDate,
            BigDecimal totalAmount,
            PaymentStatus paymentStatus,
            AdminOrderStatus adminStatus,
            StudentOrderStatus studentStatus,
            String razorpayPaymentId,
            String transactionReference,
            LocalDateTime deliveredAt,
            LocalDateTime cancelledAt,
            String cancellationReason,
            LocalDateTime createdAt,
            List<AdminOrderItemResponse> items
    ) {}

    public record PagedResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages, boolean last) {}
    public record CancelOrderRequest(String reason) {}

    // Slots
    public record SlotConfigRequest(
            @NotNull LocalTime openingTime,
            @NotNull LocalTime closingTime,
            @Min(5) @Max(120) int slotDurationMinutes,
            @Min(1) @Max(500) int maxSlotCapacity
    ) {}

    public record SlotConfigResponse(LocalTime openingTime, LocalTime closingTime, int slotDurationMinutes, int maxSlotCapacity, String timezone) {}

    public record TimeSlotResponse(
            Long id,
            LocalDate slotDate,
            LocalTime startTime,
            LocalTime endTime,
            String label,
            int enrolledCount,
            int reservedCount,
            int occupiedCount,
            int maxCapacity,
            int remainingCapacity,
            String slotStatus,
            boolean currentSlot
    ) {}

    // Transactions
    public record TransactionResponse(
            Long id,
            String transactionReference,
            String razorpayOrderId,
            String razorpayPaymentId,
            Long orderId,
            String orderTokenId,
            String studentRegistrationNumber,
            String studentName,
            BigDecimal amount,
            LocalDateTime transactionTime,
            TransactionStatus status,
            String paymentMethod,
            String failureReason
    ) {}

    public record TransactionPageResponse(
            List<TransactionResponse> content,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean last,
            BigDecimal totalSuccessfulAmount
    ) {}

    // Polls
    public record PollOptionInput(@NotBlank String dishName, String description, String imageUrl) {}
    public record CreatePollRequest(
            @NotBlank String title,
            String description,
            @NotNull LocalDateTime startTime,
            @NotNull LocalDateTime endTime,
            boolean publishImmediately,
            @NotEmpty @Size(min = 2, max = 10) List<@Valid PollOptionInput> options
    ) {}
    public record PollOptionResponse(Long id, String dishName, String description, String imageUrl, long voteCount, double percentage, boolean winner) {}
    public record PollResponse(
            Long id,
            String title,
            String description,
            LocalDateTime startTime,
            LocalDateTime endTime,
            PollStatus status,
            long totalVotes,
            Long winningOptionId,
            Long introducedDishId,
            LocalDateTime createdAt,
            LocalDateTime closedAt,
            List<PollOptionResponse> options
    ) {}
    public record SelectWinnerRequest(@NotNull Long winningOptionId) {}
    public record IntroduceWinnerToMenuRequest(
            @NotNull Long winningOptionId,
            @NotNull @DecimalMin("0.01") BigDecimal price,
            @NotNull DishCategory category,
            @Min(0) int initialQuantity,
            String description,
            String imageUrl
    ) {}

    // Admin Profile
    public record AdminProfileResponse(Long id, String adminUniqueId, String name, String mobileNumber, boolean active, LocalDateTime createdAt, LocalDateTime updatedAt) {}
    public record UpdateAdminProfileRequest(@NotBlank @Size(max = 120) String name, String mobileNumber) {}
    public record ChangePasswordRequest(@NotBlank String currentPassword, @NotBlank @Size(min = 6, max = 100) String newPassword) {}

    // Admin Suggestion Review
    public record UpdateSuggestionRequest(@NotNull SuggestionStatus status, @Size(max = 1000) String adminRemarks) {}
}
