package com.grabngo.dto;

public record AuthResponse(
        String token,
        String tokenType,
        StudentProfileResponse student
) {}
