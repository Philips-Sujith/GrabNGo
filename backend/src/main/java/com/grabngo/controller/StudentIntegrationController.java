package com.grabngo.controller;

import com.grabngo.dto.OrderDtos.OrderResponse;
import com.grabngo.dto.PollDtos.PollResponse;
import com.grabngo.dto.StudentDtos.*;
import com.grabngo.entity.enums.FoodCategory;
import com.grabngo.service.OrderService;
import com.grabngo.service.OrderService.OrderLineInput;
import com.grabngo.service.PollService;
import com.grabngo.service.StudentPortalService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Unified student controller integrating:
 * - Homepage/Menu/Cart/Slot/Poll workflows
 * - Profile, Order History, Order Again & Suggestions workflows
 * - Direct confirmed-paid order creation for Admin/Student integration
 */
@RestController
@RequestMapping("/api/student")
@PreAuthorize("hasRole('STUDENT')")
public class StudentIntegrationController {

    private final OrderService orderService;
    private final PollService pollService;
    private final StudentPortalService studentPortalService;

    public StudentIntegrationController(
            OrderService orderService,
            PollService pollService,
            StudentPortalService studentPortalService) {
        this.orderService = orderService;
        this.pollService = pollService;
        this.studentPortalService = studentPortalService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardDto> getDashboard(Authentication authentication) {
        return ResponseEntity.ok(studentPortalService.getDashboard(authentication.getName()));
    }

    @GetMapping("/profile")
    public ResponseEntity<StudentProfileResponse> getProfile(Authentication authentication) {
        return ResponseEntity.ok(studentPortalService.getProfile(authentication.getName()));
    }

    @PutMapping("/profile")
    public ResponseEntity<StudentProfileResponse> updateProfile(
            Authentication authentication,
            @Valid @RequestBody StudentProfileUpdateRequest request) {
        return ResponseEntity.ok(studentPortalService.updateProfile(authentication.getName(), request));
    }

    @GetMapping("/menu")
    public ResponseEntity<List<DishDto>> getMenu(
            @RequestParam(required = false) FoodCategory category,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String sort) {
        return ResponseEntity.ok(studentPortalService.getMenu(category, search, sort));
    }

    @GetMapping("/menu/{id}")
    public ResponseEntity<DishDto> getDish(@PathVariable Long id) {
        return ResponseEntity.ok(studentPortalService.getDish(id));
    }

    @PostMapping("/cart/validate")
    public ResponseEntity<CartValidationResponse> validateCart(@Valid @RequestBody CartValidationRequest request) {
        return ResponseEntity.ok(studentPortalService.validateCart(request));
    }

    @GetMapping("/slots")
    public ResponseEntity<List<TimeSlotDto>> getSlots(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(studentPortalService.getAvailableSlots(date));
    }

    @GetMapping({"/orders", "/orders/history"})
    public ResponseEntity<List<StudentOrderDto>> getMyOrders(Authentication authentication) {
        return ResponseEntity.ok(studentPortalService.getOrderHistory(authentication.getName()));
    }

    @GetMapping("/orders/{id}")
    public ResponseEntity<StudentOrderDto> getOrder(
            Authentication authentication,
            @PathVariable Long id) {
        return ResponseEntity.ok(studentPortalService.getOrderById(authentication.getName(), id));
    }

    @PostMapping("/orders/{orderId}/order-again")
    public ResponseEntity<OrderAgainResponse> prepareOrderAgain(
            Authentication authentication,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(studentPortalService.prepareOrderAgain(authentication.getName(), orderId));
    }

    @PostMapping("/orders")
    public ResponseEntity<?> placeOrder(
            @Valid @RequestBody CreateStudentOrderRequest request,
            Authentication authentication) {
        if (request.razorpayPaymentId() != null && !request.razorpayPaymentId().isBlank()) {
            List<OrderLineInput> lines = request.items().stream()
                    .map(i -> new OrderLineInput(
                            i.dailyMenuItemId() != null ? i.dailyMenuItemId() : i.dishId(),
                            i.quantity()))
                    .toList();
            OrderResponse created = orderService.createConfirmedPaidOrder(
                    authentication.getName(),
                    request.timeSlotId(),
                    lines,
                    request.razorpayPaymentId(),
                    request.razorpayOrderId()
            );
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(studentPortalService.createPendingOrder(authentication.getName(), request));
    }

    @GetMapping("/polls/active")
    public ResponseEntity<List<StudentPollDto>> getActivePolls(Authentication authentication) {
        return ResponseEntity.ok(studentPortalService.getActivePolls(authentication.getName()));
    }

    @PostMapping("/polls/{id}/vote")
    public ResponseEntity<PollResponse> castVote(
            @PathVariable Long id,
            @Valid @RequestBody VoteRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(pollService.castStudentVote(id, request.optionId(), authentication.getName()));
    }

    @GetMapping({"/suggestions", "/suggestions/my"})
    public ResponseEntity<List<SuggestionResponse>> getMySuggestions(Authentication authentication) {
        return ResponseEntity.ok(studentPortalService.getMySuggestions(authentication.getName()));
    }

    @PostMapping("/suggestions")
    public ResponseEntity<SuggestionResponse> submitSuggestion(
            Authentication authentication,
            @Valid @RequestBody SuggestionCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(studentPortalService.submitSuggestion(authentication.getName(), request));
    }
}
