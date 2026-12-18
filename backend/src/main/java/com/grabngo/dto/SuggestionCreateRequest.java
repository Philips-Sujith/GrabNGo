package com.grabngo.dto;

import com.grabngo.entity.SuggestionCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SuggestionCreateRequest(
        @NotNull(message = "Please select a suggestion or complaint category.")
        SuggestionCategory category,

        Long relatedDishId,

        @NotBlank(message = "Please enter a description or message.")
        @Size(min = 5, max = 2000, message = "Description must be between 5 and 2000 characters.")
        String description
) {}
