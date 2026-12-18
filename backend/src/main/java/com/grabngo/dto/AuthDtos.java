package com.grabngo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class AuthDtos {
    private AuthDtos() {}

    public record AdminLoginRequest(
            @NotBlank(message = "Admin Unique ID is required") String adminUniqueId,
            @NotBlank(message = "Password is required") String password
    ) {}

    public record StudentLoginRequest(
            String registrationNumber,
            String email,
            @NotBlank(message = "Password is required") String password
    ) {}

    public record StudentRegisterRequest(
            @NotBlank(message = "Registration number is required")
            @Size(min = 4, max = 50, message = "Registration number must be between 4 and 50 characters")
            @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Registration number may only contain letters, numbers, hyphens, and underscores")
            String registrationNumber,

            String fullName,
            String name,

            String email,

            @NotBlank(message = "Mobile number is required")
            @Pattern(regexp = "^[0-9]{10}$", message = "Mobile number must be a valid 10-digit number")
            String mobileNumber,

            @NotBlank(message = "Password is required")
            @Size(min = 6, max = 100, message = "Password must be at least 6 characters long")
            String password,

            String confirmPassword
    ) {}

    public record AuthResponse(
            String token,
            String role,
            String userId,
            String name,
            String mobileNumber,
            String email,
            LocalDateTime createdAt
    ) {
        public AuthResponse(String token, String role, String userId, String name, String mobileNumber) {
            this(token, role, userId, name, mobileNumber, null, null);
        }
    }
}
