package com.grabngo.controller;

import com.grabngo.dto.AuthDtos.StudentProfileUpdateRequest;
import com.grabngo.dto.AuthDtos.UserProfileDto;
import com.grabngo.dto.StudentDtos.*;
import com.grabngo.entity.DishCategory;
import com.grabngo.security.AuthPrincipal;
import com.grabngo.service.AuthService;
import com.grabngo.service.MenuService;
import com.grabngo.service.SlotService;
import com.grabngo.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/student")
@PreAuthorize("hasRole('STUDENT')")
public class StudentController {

    private final StudentService studentService;
    private final MenuService menuService;
    private final SlotService slotService;
    private final AuthService authService;

    public StudentController(
            StudentService studentService,
            MenuService menuService,
            SlotService slotService,
            AuthService authService) {
        this.studentService = studentService;
        this.menuService = menuService;
        this.slotService = slotService;
        this.authService = authService;
    }

    @GetMapping("/dashboard")
    public DashboardDto getDashboard(@AuthenticationPrincipal AuthPrincipal principal) {
        return studentService.getDashboard(principal.getUserId());
    }

    @GetMapping("/menu")
    public List<DishDto> getMenu(
            @RequestParam(required = false) DishCategory category,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String sort) {
        return menuService.getStudentMenu(category, search, sort);
    }

    @GetMapping("/menu/{id}")
    public DishDto getDish(@PathVariable Long id) {
        return menuService.getStudentDish(id);
    }

    @PostMapping("/cart/validate")
    public CartValidationResponse validateCart(@Valid @RequestBody CartValidationRequest request) {
        return studentService.validateCart(request);
    }

    @GetMapping("/slots")
    public List<TimeSlotDto> getSlots(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return slotService.getStudentSlots(date);
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDto createOrder(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody CreateOrderRequest request) {
        return studentService.createOrder(principal.getUserId(), request);
    }

    @GetMapping("/orders")
    public List<OrderDto> getOrders(@AuthenticationPrincipal AuthPrincipal principal) {
        return studentService.getOrderHistory(principal.getUserId());
    }

    @GetMapping("/orders/history")
    public List<OrderDto> getOrderHistory(@AuthenticationPrincipal AuthPrincipal principal) {
        return studentService.getOrderHistory(principal.getUserId());
    }

    @GetMapping("/orders/{id}")
    public OrderDto getOrder(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id) {
        return studentService.getOrder(principal.getUserId(), id);
    }

    @PostMapping("/orders/{id}/order-again")
    public OrderAgainResponse prepareOrderAgain(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id) {
        return studentService.prepareOrderAgain(principal.getUserId(), id);
    }

    @GetMapping("/profile")
    public UserProfileDto getProfile(@AuthenticationPrincipal AuthPrincipal principal) {
        return authService.getStudentProfile(principal.getUserId());
    }

    @PutMapping("/profile")
    public UserProfileDto updateProfile(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody StudentProfileUpdateRequest request) {
        return authService.updateStudentProfile(principal.getUserId(), request);
    }

    @GetMapping("/polls/active")
    public List<PollDto> getActivePolls(@AuthenticationPrincipal AuthPrincipal principal) {
        return studentService.getActivePolls(principal.getUserId());
    }

    @PostMapping("/polls/{id}/vote")
    public PollDto voteInPoll(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody VoteRequest request) {
        return studentService.voteInPoll(principal.getUserId(), id, request.optionId());
    }

    @PostMapping("/suggestions")
    @ResponseStatus(HttpStatus.CREATED)
    public SuggestionDto createSuggestion(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody SuggestionRequest request) {
        return studentService.createSuggestion(principal.getUserId(), request);
    }

    @GetMapping("/suggestions")
    public List<SuggestionDto> getSuggestions(@AuthenticationPrincipal AuthPrincipal principal) {
        return studentService.getMySuggestions(principal.getUserId());
    }

    @GetMapping("/suggestions/my")
    public List<SuggestionDto> getMySuggestions(@AuthenticationPrincipal AuthPrincipal principal) {
        return studentService.getMySuggestions(principal.getUserId());
    }
}
