package com.grabngo.security;

import com.grabngo.entity.Role;
import java.security.Principal;

public class AuthPrincipal implements Principal {

    private final Long userId;
    private final String subject;
    private final Role role;
    private final String displayName;
    private final String email;

    public AuthPrincipal(Long userId, String subject, Role role, String displayName, String email) {
        this.userId = userId;
        this.subject = subject;
        this.role = role;
        this.displayName = displayName;
        this.email = email;
    }

    @Override
    public String getName() {
        return subject;
    }

    public Long getUserId() { return userId; }
    public String getSubject() { return subject; }
    public String getRegistrationNumber() { return subject; }
    public Role getRole() { return role; }
    public String getDisplayName() { return displayName; }
    public String getEmail() { return email; }
}
