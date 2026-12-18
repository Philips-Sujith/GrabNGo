package com.grabngo.dto;

import com.grabngo.entity.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class AuthDtos {

    private AuthDtos() {}

    /**
     * Flexible student login accepting either email or registrationNumber.
     */
    public record LoginRequest(
            String email,
            String registrationNumber,
            @NotBlank(message = "Password is required") String password
    ) {
        public String resolveIdentifier() {
            if (registrationNumber != null && !registrationNumber.isBlank()) {
                return registrationNumber.trim();
            }
            return email != null ? email.trim() : "";
        }
    }

    public record RegisterRequest(
            @NotBlank(message = "Registration number is required") String registrationNumber,
            @NotBlank(message = "Name is required") String name,
            String email,
            @NotBlank(message = "Password is required")
            @Size(min = 6, message = "Password must be at least 6 characters")
            String password,
            String confirmPassword,
            String phone
    ) {}

    public record AdminLoginRequest(
            @NotBlank(message = "Admin ID is required") String adminUniqueId,
            @NotBlank(message = "Password is required") String password
    ) {}

    public record UserProfileDto(
            Long id,
            String registrationNumber,
            String name,
            String fullName,
            String email,
            Role role,
            String phone,
            String mobileNumber,
            LocalDateTime createdAt
    ) {}

    public record AuthResponse(
            String token,
            String tokenType,
            UserProfileDto user,
            UserProfileDto student
    ) {
        public AuthResponse(String token, UserProfileDto user) {
            this(token, "Bearer", user, user);
        }
    }

    public record AdminAuthResponse(
            String token,
            String role,
            String userId,
            String name
    ) {}

    public record StudentProfileUpdateRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 120)
            String fullName,
            @NotBlank(message = "Mobile number is required")
            @Size(max = 20)
            String mobileNumber,
            String currentPassword,
            String newPassword,
            String confirmNewPassword
    ) {}
}
