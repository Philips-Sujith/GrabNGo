package com.grabngo.controller;

import com.grabngo.dto.StudentProfileResponse;
import com.grabngo.dto.StudentProfileUpdateRequest;
import com.grabngo.security.AuthPrincipal;
import com.grabngo.service.StudentProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/student/profile")
public class StudentProfileController {

    private final StudentProfileService studentProfileService;

    public StudentProfileController(StudentProfileService studentProfileService) {
        this.studentProfileService = studentProfileService;
    }

    @GetMapping
    public ResponseEntity<StudentProfileResponse> getProfile(@AuthenticationPrincipal AuthPrincipal principal) {
        return ResponseEntity.ok(studentProfileService.getProfile(principal.getUserId()));
    }

    @PutMapping
    public ResponseEntity<StudentProfileResponse> updateProfile(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody StudentProfileUpdateRequest request) {
        return ResponseEntity.ok(studentProfileService.updateProfile(principal.getUserId(), request));
    }
}
