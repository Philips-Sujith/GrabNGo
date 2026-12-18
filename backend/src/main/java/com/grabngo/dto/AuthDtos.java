package com.grabngo.dto;

import com.grabngo.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public final class AuthDtos {

    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank String email,
            @NotBlank String password
    ) {}

    public record RegisterRequest(
            @NotBlank String registrationNumber,
            @NotBlank String name,
            @Email @NotBlank String email,
            @NotBlank String password,
            String phone
    ) {}

    public record UserProfileDto(
            Long id,
            String registrationNumber,
            String name,
            String email,
            Role role,
            String phone
    ) {}

    public record AuthResponse(
            String token,
            UserProfileDto user
    ) {}
}
