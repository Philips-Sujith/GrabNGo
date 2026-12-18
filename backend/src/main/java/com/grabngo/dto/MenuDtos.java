package com.grabngo.dto;

import com.grabngo.entity.enums.FoodCategory;
import com.grabngo.entity.enums.MenuAvailabilityStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public final class MenuDtos {
    private MenuDtos() {}

    public record MenuItemResponse(
            Long id,
            Long dishId,
            String dishName,
            String description,
            BigDecimal price,
            FoodCategory category,
            String imageUrl,
            int initialQuantity,
            int remainingQuantity,
            MenuAvailabilityStatus availabilityStatus,
            LocalDate menuDate,
            boolean orderable
    ) {}

    public record CreateMenuItemRequest(
            @NotBlank(message = "Dish name is required")
            @Size(max = 150, message = "Dish name must be at most 150 characters")
            String dishName,

            @Size(max = 600, message = "Description must be at most 600 characters")
            String description,

            @NotNull(message = "Price is required")
            @DecimalMin(value = "0.01", message = "Price must be greater than zero")
            BigDecimal price,

            @NotNull(message = "Food category (VEG or NON_VEG) is required")
            FoodCategory category,

            @NotNull(message = "Initial quantity is required")
            @Min(value = 0, message = "Initial quantity cannot be negative")
            Integer initialQuantity,

            @Size(max = 1000, message = "Image URL is too long")
            String imageUrl
    ) {}

    public record UpdateMenuItemRequest(
            @NotBlank(message = "Dish name is required")
            @Size(max = 150, message = "Dish name must be at most 150 characters")
            String dishName,

            @Size(max = 600, message = "Description must be at most 600 characters")
            String description,

            @NotNull(message = "Price is required")
            @DecimalMin(value = "0.01", message = "Price must be greater than zero")
            BigDecimal price,

            @NotNull(message = "Food category is required")
            FoodCategory category,

            @NotNull(message = "Quantity is required")
            @Min(value = 0, message = "Quantity cannot be negative")
            Integer remainingQuantity,

            @Size(max = 1000, message = "Image URL is too long")
            String imageUrl
    ) {}

    public record UpdateAvailabilityRequest(
            @NotNull(message = "Availability status is required")
            MenuAvailabilityStatus status
    ) {}
}
