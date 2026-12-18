package com.grabngo.entity;

/**
 * Categories for student suggestions and grievances.
 */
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
}
