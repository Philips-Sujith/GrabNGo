package com.grabngo.dto;

import jakarta.validation.constraints.NotBlank;

public final class AuthDtos {
    private AuthDtos() {}

    public record AdminLoginRequest(
            @NotBlank(message = "Admin Unique ID is required") String adminUniqueId,
            @NotBlank(message = "Password is required") String password
    ) {}

    public record StudentLoginRequest(
            @NotBlank(message = "Registration number is required") String registrationNumber,
            @NotBlank(message = "Password is required") String password
    ) {}

    public record AuthResponse(
            String token,
            String role,
            String userId,
            String name,
            String mobileNumber
    ) {}
}
