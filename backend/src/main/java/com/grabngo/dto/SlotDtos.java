package com.grabngo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

public final class SlotDtos {
    private SlotDtos() {}

    public record SlotConfigRequest(
            @NotNull(message = "Opening time is required") LocalTime openingTime,
            @NotNull(message = "Closing time is required") LocalTime closingTime,
            @Min(value = 5, message = "Slot duration must be at least 5 minutes")
            @Max(value = 120, message = "Slot duration must be at most 120 minutes")
            int slotDurationMinutes,
            @Min(value = 1, message = "Max capacity must be at least 1")
            @Max(value = 500, message = "Max capacity must be at most 500")
            int maxSlotCapacity
    ) {}

    public record SlotConfigResponse(
            LocalTime openingTime,
            LocalTime closingTime,
            int slotDurationMinutes,
            int maxSlotCapacity,
            String timezone
    ) {}

    public record TimeSlotResponse(
            Long id,
            LocalDate slotDate,
            LocalTime startTime,
            LocalTime endTime,
            String label,
            int enrolledCount,
            int maxCapacity,
            int remainingCapacity,
            String slotStatus,
            boolean currentSlot
    ) {}
}
