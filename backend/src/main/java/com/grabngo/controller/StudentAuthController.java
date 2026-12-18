package com.grabngo.controller;

import com.grabngo.dto.AuthResponse;
import com.grabngo.dto.StudentLoginRequest;
import com.grabngo.dto.StudentProfileResponse;
import com.grabngo.dto.StudentRegisterRequest;
import com.grabngo.service.StudentAuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth/student")
public class StudentAuthController {

    private final StudentAuthService studentAuthService;

    public StudentAuthController(StudentAuthService studentAuthService) {
        this.studentAuthService = studentAuthService;
    }

    @PostMapping("/register")
    public ResponseEntity<StudentProfileResponse> register(@Valid @RequestBody StudentRegisterRequest request) {
        StudentProfileResponse created = studentAuthService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody StudentLoginRequest request) {
        return ResponseEntity.ok(studentAuthService.login(request));
    }
}
