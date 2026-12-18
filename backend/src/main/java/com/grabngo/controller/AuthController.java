package com.grabngo.controller;

import com.grabngo.dto.AuthDtos.AdminLoginRequest;
import com.grabngo.dto.AuthDtos.AuthResponse;
import com.grabngo.dto.AuthDtos.StudentLoginRequest;
import com.grabngo.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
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

    @PostMapping("/student/login")
    public ResponseEntity<AuthResponse> studentLogin(@Valid @RequestBody StudentLoginRequest request) {
        return ResponseEntity.ok(authService.studentLogin(request));
    }
}
