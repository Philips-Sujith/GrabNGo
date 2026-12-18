package com.grabngo.entity.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum SuggestionCategory {
    FOOD_QUALITY("Food Quality Complaint"),
    NEW_DISH_SUGGESTION("Suggestion for New Dish"),
    PRICING_SUGGESTION("Pricing Suggestion"),
    SERVICE_GRIEVANCE("Service-Related Grievance"),
    GENERAL_FEEDBACK("General Feedback");

    private final String label;

    SuggestionCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @JsonCreator
    public static SuggestionCategory fromValue(String raw) {
        if (raw == null) return null;
        return switch (raw.trim().toUpperCase()) {
            case "FOOD_QUALITY" -> FOOD_QUALITY;
            case "NEW_DISH_SUGGESTION", "NEW_DISHES" -> NEW_DISH_SUGGESTION;
            case "PRICING_SUGGESTION", "PRICING" -> PRICING_SUGGESTION;
            case "SERVICE_GRIEVANCE", "CANTEEN_SERVICES" -> SERVICE_GRIEVANCE;
            case "GENERAL_FEEDBACK", "GENERAL_GRIEVANCES" -> GENERAL_FEEDBACK;
            default -> throw new IllegalArgumentException("Unknown suggestion category: " + raw);
        };
    }
}
