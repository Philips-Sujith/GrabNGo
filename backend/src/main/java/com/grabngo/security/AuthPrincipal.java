package com.grabngo.security;

import com.grabngo.entity.Role;

/**
 * Authenticated principal extracted from the verified JWT token.
 * All student APIs must read the student identity from this principal.
 */
public class AuthPrincipal {
    private final Long userId;
    private final String registrationNumber;
    private final Role role;

    public AuthPrincipal(Long userId, String registrationNumber, Role role) {
        this.userId = userId;
        this.registrationNumber = registrationNumber;
        this.role = role;
    }

    public Long getUserId() {
        return userId;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public Role getRole() {
        return role;
    }
}
