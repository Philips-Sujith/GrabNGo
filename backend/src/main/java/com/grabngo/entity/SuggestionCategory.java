package com.grabngo.entity;

public enum SuggestionCategory {
    FOOD_QUALITY("Food Quality"),
    NEW_DISHES("New Dishes"),
    PRICING("Pricing"),
    CANTEEN_SERVICES("Canteen Services"),
    GENERAL_GRIEVANCES("General Grievances");

    private final String label;

    SuggestionCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
