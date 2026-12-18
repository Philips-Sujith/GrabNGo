package com.grabngo.service;

import com.grabngo.dto.SuggestionCreateRequest;
import com.grabngo.dto.SuggestionResponse;
import com.grabngo.entity.MenuItem;
import com.grabngo.entity.Suggestion;
import com.grabngo.entity.SuggestionStatus;
import com.grabngo.entity.User;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.MenuItemRepository;
import com.grabngo.repository.SuggestionRepository;
import com.grabngo.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StudentSuggestionService {

    private final SuggestionRepository suggestionRepository;
    private final UserRepository userRepository;
    private final MenuItemRepository menuItemRepository;

    public StudentSuggestionService(
            SuggestionRepository suggestionRepository,
            UserRepository userRepository,
            MenuItemRepository menuItemRepository) {
        this.suggestionRepository = suggestionRepository;
        this.userRepository = userRepository;
        this.menuItemRepository = menuItemRepository;
    }

    @Transactional(readOnly = true)
    public List<SuggestionResponse> getMySuggestions(Long studentId) {
        return suggestionRepository.findByStudentIdOrderByCreatedAtDesc(studentId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public SuggestionResponse submitSuggestion(Long studentId, SuggestionCreateRequest request) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student account not found."));

        MenuItem relatedDish = null;
        String relatedDishName = null;
        if (request.relatedDishId() != null) {
            relatedDish = menuItemRepository.findById(request.relatedDishId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Selected dish was not found."));
            relatedDishName = relatedDish.getName();
        }

        Suggestion suggestion = new Suggestion();
        suggestion.setStudent(student);
        suggestion.setCategory(request.category());
        suggestion.setRelatedDish(relatedDish);
        suggestion.setRelatedDishName(relatedDishName);
        suggestion.setDescription(request.description().trim());
        suggestion.setStatus(SuggestionStatus.SUBMITTED);

        Suggestion saved = suggestionRepository.save(suggestion);
        return toResponse(saved);
    }

    private SuggestionResponse toResponse(Suggestion suggestion) {
        return new SuggestionResponse(
                suggestion.getId(),
                suggestion.getCategory(),
                suggestion.getCategory().getLabel(),
                suggestion.getRelatedDish() != null ? suggestion.getRelatedDish().getId() : null,
                suggestion.getRelatedDishName(),
                suggestion.getDescription(),
                suggestion.getStatus(),
                suggestion.getAdminRemarks(),
                suggestion.getCreatedAt(),
                suggestion.getReviewedAt()
        );
    }
}
