package com.grabngo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class ProfileDtos {
    private ProfileDtos() {}

    public record AdminProfileResponse(
            Long id,
            String adminUniqueId,
            String name,
            String mobileNumber,
            boolean active,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {}

    public record UpdateAdminProfileRequest(
            @NotBlank(message = "Name is required")
            @Size(max = 120, message = "Name must be at most 120 characters")
            String name,

            @Pattern(regexp = "^$|^[0-9+\\-\\s]{7,20}$", message = "Invalid mobile number format")
            String mobileNumber
    ) {}

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required")
            String currentPassword,

            @NotBlank(message = "New password is required")
            @Size(min = 6, max = 100, message = "New password must be between 6 and 100 characters")
            String newPassword
    ) {}
}
