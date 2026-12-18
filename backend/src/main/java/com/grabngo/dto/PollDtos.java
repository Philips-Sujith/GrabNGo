package com.grabngo.dto;

import com.grabngo.entity.enums.FoodCategory;
import com.grabngo.entity.enums.PollStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class PollDtos {
    private PollDtos() {}

    public record PollOptionInput(
            @NotBlank(message = "Option dish name is required")
            @Size(max = 150)
            String dishName,
            @Size(max = 500)
            String description,
            @Size(max = 1000)
            String imageUrl
    ) {}

    public record CreatePollRequest(
            @NotBlank(message = "Poll title is required")
            @Size(max = 180)
            String title,
            @Size(max = 800)
            String description,
            @NotNull(message = "Start time is required")
            LocalDateTime startTime,
            @NotNull(message = "End time is required")
            LocalDateTime endTime,
            boolean publishImmediately,
            @NotEmpty(message = "At least 2 dish options are required")
            @Size(min = 2, message = "At least 2 dish options are required")
            List<@Valid PollOptionInput> options
    ) {}

    public record PollOptionResponse(
            Long id,
            String dishName,
            String description,
            String imageUrl,
            long voteCount,
            double percentage,
            boolean winner
    ) {}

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

    public record SelectWinnerRequest(
            @NotNull(message = "Winning option ID is required") Long winningOptionId
    ) {}

    public record IntroduceWinnerToMenuRequest(
            @NotNull(message = "Winning option ID is required") Long winningOptionId,
            @NotNull(message = "Price is required") @DecimalMin("0.01") BigDecimal price,
            @NotNull(message = "Category is required") FoodCategory category,
            @Min(0) int initialQuantity,
            String description,
            String imageUrl
    ) {}
}
