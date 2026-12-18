package com.grabngo.entity;

/**
 * Shared student-facing and admin-managed order delivery statuses.
 */
public enum OrderDeliveryStatus {
    CONFIRMED("Confirmed"),
    RECEIVED("Received"),
    NOT_DELIVERED("Not Delivered"),
    CANCELLED("Cancelled");

    private final String displayLabel;

    OrderDeliveryStatus(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }
}
