package com.grabngo.controller;

import com.grabngo.dto.StudentDtos.*;
import com.grabngo.entity.DishCategory;
import com.grabngo.entity.User;
import com.grabngo.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/student")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("/dashboard")
    public DashboardDto getDashboard(@AuthenticationPrincipal User student) {
        return studentService.getDashboard(student);
    }

    @GetMapping("/menu")
    public List<DishDto> getMenu(
            @RequestParam(required = false) DishCategory category,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String sort) {
        return studentService.getMenu(category, search, sort);
    }

    @GetMapping("/menu/{id}")
    public DishDto getDish(@PathVariable Long id) {
        return studentService.getDish(id);
    }

    @PostMapping("/cart/validate")
    public CartValidationResponse validateCart(@Valid @RequestBody CartValidationRequest request) {
        return studentService.validateCart(request);
    }

    @GetMapping("/slots")
    public List<TimeSlotDto> getSlots(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return studentService.getAvailableSlots(date);
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDto createOrder(
            @AuthenticationPrincipal User student,
            @Valid @RequestBody CreateOrderRequest request) {
        return studentService.createOrder(student, request);
    }

    @GetMapping("/orders/{id}")
    public OrderDto getOrder(
            @AuthenticationPrincipal User student,
            @PathVariable Long id) {
        return studentService.getOrder(student, id);
    }

    @GetMapping("/polls/active")
    public List<PollDto> getActivePolls(@AuthenticationPrincipal User student) {
        return studentService.getActivePolls(student);
    }

    @PostMapping("/polls/{id}/vote")
    public PollDto voteInPoll(
            @AuthenticationPrincipal User student,
            @PathVariable Long id,
            @Valid @RequestBody VoteRequest request) {
        return studentService.voteInPoll(student, id, request.optionId());
    }

    @PostMapping("/suggestions")
    @ResponseStatus(HttpStatus.CREATED)
    public SuggestionDto createSuggestion(
            @AuthenticationPrincipal User student,
            @Valid @RequestBody SuggestionRequest request) {
        return studentService.createSuggestion(student, request);
    }

    @GetMapping("/suggestions/my")
    public List<SuggestionDto> getMySuggestions(@AuthenticationPrincipal User student) {
        return studentService.getMySuggestions(student);
    }
}
