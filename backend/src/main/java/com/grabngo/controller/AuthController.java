package com.grabngo.controller;

import com.grabngo.dto.AuthDtos.*;
import com.grabngo.entity.Role;
import com.grabngo.exception.ApiException;
import com.grabngo.security.AuthPrincipal;
import com.grabngo.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.studentLogin(request);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.registerStudent(request);
    }

    @PostMapping("/student/login")
    public AuthResponse studentLogin(@Valid @RequestBody LoginRequest request) {
        return authService.studentLogin(request);
    }

    @PostMapping("/student/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse studentRegister(@Valid @RequestBody RegisterRequest request) {
        return authService.registerStudent(request);
    }

    @PostMapping("/admin/login")
    public AdminAuthResponse adminLogin(@Valid @RequestBody AdminLoginRequest request) {
        return authService.adminLogin(request);
    }

    @GetMapping("/me")
    public Object me(@AuthenticationPrincipal AuthPrincipal principal) {
        if (principal == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required");
        }
        if (principal.getRole() == Role.ADMIN) {
            return new AdminAuthResponse(null, Role.ADMIN.name(), principal.getSubject(), principal.getDisplayName());
        }
        return authService.getStudentProfile(principal.getUserId());
    }
}
