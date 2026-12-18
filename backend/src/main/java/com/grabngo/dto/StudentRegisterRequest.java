package com.grabngo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record StudentRegisterRequest(
        @NotBlank(message = "Registration number is required.")
        @Size(min = 4, max = 50, message = "Registration number must be between 4 and 50 characters.")
        @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Registration number may only contain letters, numbers, hyphens, and underscores.")
        String registrationNumber,

        @NotBlank(message = "Full name is required.")
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters.")
        String fullName,

        @NotBlank(message = "Mobile number is required.")
        @Pattern(regexp = "^[0-9]{10}$", message = "Mobile number must be a valid 10-digit number.")
        String mobileNumber,

        @NotBlank(message = "Password is required.")
        @Size(min = 6, max = 100, message = "Password must be at least 6 characters long.")
        String password,

        @NotBlank(message = "Please confirm your password.")
        String confirmPassword
) {}
