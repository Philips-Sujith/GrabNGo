package com.grabngo.dto;

import jakarta.validation.constraints.NotBlank;

public record StudentLoginRequest(
        @NotBlank(message = "Registration number is required.")
        String registrationNumber,

        @NotBlank(message = "Password is required.")
        String password
) {}
