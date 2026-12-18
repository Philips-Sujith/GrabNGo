package com.grabngo.service;

import com.grabngo.dto.AdminDtos.UpdateSuggestionRequest;
import com.grabngo.dto.StudentDtos.SuggestionDto;
import com.grabngo.entity.Suggestion;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.SuggestionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AdminSuggestionService {

    private final SuggestionRepository suggestionRepository;
    private final DtoMapper mapper;
    private final Clock canteenClock;

    public AdminSuggestionService(
            SuggestionRepository suggestionRepository,
            DtoMapper mapper,
            Clock canteenClock) {
        this.suggestionRepository = suggestionRepository;
        this.mapper = mapper;
        this.canteenClock = canteenClock;
    }

    @Transactional(readOnly = true)
    public List<SuggestionDto> getAllSuggestions() {
        return suggestionRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(mapper::toSuggestionDto)
                .toList();
    }

    @Transactional
    public SuggestionDto updateSuggestion(Long id, UpdateSuggestionRequest request) {
        Suggestion suggestion = suggestionRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SUGGESTION_NOT_FOUND", "Suggestion not found"));
        suggestion.setStatus(request.status());
        suggestion.setAdminRemarks(request.adminRemarks() != null ? request.adminRemarks().trim() : null);
        suggestion.setReviewedAt(LocalDateTime.now(canteenClock));
        return mapper.toSuggestionDto(suggestionRepository.save(suggestion));
    }
}
