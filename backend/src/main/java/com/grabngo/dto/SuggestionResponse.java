package com.grabngo.dto;

import com.grabngo.entity.SuggestionCategory;
import com.grabngo.entity.SuggestionStatus;
import java.time.LocalDateTime;

public record SuggestionResponse(
        Long id,
        SuggestionCategory category,
        String categoryLabel,
        Long relatedDishId,
        String relatedDishName,
        String description,
        SuggestionStatus status,
        String adminRemarks,
        LocalDateTime createdAt,
        LocalDateTime reviewedAt
) {}
