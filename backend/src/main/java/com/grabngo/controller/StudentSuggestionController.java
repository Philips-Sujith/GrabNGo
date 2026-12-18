package com.grabngo.controller;

import com.grabngo.dto.SuggestionCreateRequest;
import com.grabngo.dto.SuggestionResponse;
import com.grabngo.security.AuthPrincipal;
import com.grabngo.service.StudentSuggestionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/student/suggestions")
public class StudentSuggestionController {

    private final StudentSuggestionService studentSuggestionService;

    public StudentSuggestionController(StudentSuggestionService studentSuggestionService) {
        this.studentSuggestionService = studentSuggestionService;
    }

    @GetMapping
    public ResponseEntity<List<SuggestionResponse>> getMySuggestions(
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ResponseEntity.ok(studentSuggestionService.getMySuggestions(principal.getUserId()));
    }

    @PostMapping
    public ResponseEntity<SuggestionResponse> submitSuggestion(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody SuggestionCreateRequest request) {
        SuggestionResponse created = studentSuggestionService.submitSuggestion(principal.getUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
