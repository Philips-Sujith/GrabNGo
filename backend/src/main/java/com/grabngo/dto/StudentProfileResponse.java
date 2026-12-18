package com.grabngo.dto;

import com.grabngo.entity.Role;
import java.time.LocalDateTime;

public record StudentProfileResponse(
        Long id,
        String registrationNumber,
        String fullName,
        String mobileNumber,
        Role role,
        LocalDateTime createdAt
) {}
