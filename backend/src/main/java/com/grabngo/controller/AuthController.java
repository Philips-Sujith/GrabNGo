package com.grabngo.controller;

import com.grabngo.dto.AuthDtos.AdminLoginRequest;
import com.grabngo.dto.AuthDtos.AuthResponse;
import com.grabngo.dto.AuthDtos.StudentLoginRequest;
import com.grabngo.dto.AuthDtos.StudentRegisterRequest;
import com.grabngo.exception.ApiException;
import com.grabngo.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/admin/login")
    public ResponseEntity<AuthResponse> adminLogin(@Valid @RequestBody AdminLoginRequest request) {
        return ResponseEntity.ok(authService.adminLogin(request));
    }

    @PostMapping({"/student/login", "/login"})
    public ResponseEntity<AuthResponse> studentLogin(@Valid @RequestBody StudentLoginRequest request) {
        return ResponseEntity.ok(authService.studentLogin(request));
    }

    @PostMapping({"/student/register", "/register"})
    public ResponseEntity<AuthResponse> studentRegister(@Valid @RequestBody StudentRegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.studentRegister(request));
    }

    @GetMapping("/me")
    public ResponseEntity<AuthResponse> me(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        String role = authentication.getAuthorities().stream()
                .map(a -> a.getAuthority().replace("ROLE_", ""))
                .findFirst()
                .orElse("STUDENT");
        return ResponseEntity.ok(authService.getCurrentUserProfile(authentication.getName(), role));
    }
}
