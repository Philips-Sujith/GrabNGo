package com.grabngo.controller;

import com.grabngo.dto.AdminDtos.UpdateSuggestionRequest;
import com.grabngo.dto.StudentDtos.SuggestionDto;
import com.grabngo.service.AdminSuggestionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/suggestions")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSuggestionController {

    private final AdminSuggestionService suggestionService;

    public AdminSuggestionController(AdminSuggestionService suggestionService) {
        this.suggestionService = suggestionService;
    }

    @GetMapping
    public ResponseEntity<List<SuggestionDto>> getAllSuggestions() {
        return ResponseEntity.ok(suggestionService.getAllSuggestions());
    }

    @PatchMapping("/{id}")
    public ResponseEntity<SuggestionDto> updateSuggestion(
            @PathVariable Long id,
            @Valid @RequestBody UpdateSuggestionRequest request) {
        return ResponseEntity.ok(suggestionService.updateSuggestion(id, request));
    }
}
