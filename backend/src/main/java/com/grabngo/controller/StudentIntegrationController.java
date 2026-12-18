package com.grabngo.controller;

import com.grabngo.dto.OrderDtos.OrderResponse;
import com.grabngo.dto.PollDtos.PollResponse;
import com.grabngo.service.OrderService;
import com.grabngo.service.OrderService.OrderLineInput;
import com.grabngo.service.PollService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Shared student integration endpoints so student ordering, order tracking (RECEIVED / NOT_DELIVERED),
 * and poll voting work seamlessly against the same database and services.
 */
@RestController
@RequestMapping("/api/student")
@PreAuthorize("hasRole('STUDENT')")
public class StudentIntegrationController {

    private final OrderService orderService;
    private final PollService pollService;

    public StudentIntegrationController(OrderService orderService, PollService pollService) {
        this.orderService = orderService;
        this.pollService = pollService;
    }

    @GetMapping("/orders")
    public ResponseEntity<List<OrderResponse>> getMyOrders(Authentication authentication) {
        return ResponseEntity.ok(orderService.getStudentOrders(authentication.getName()));
    }

    @PostMapping("/orders")
    public ResponseEntity<OrderResponse> placeOrder(@Valid @RequestBody StudentOrderRequest request,
                                                    Authentication authentication) {
        List<OrderLineInput> lines = request.items().stream()
                .map(i -> new OrderLineInput(i.dailyMenuItemId(), i.quantity()))
                .toList();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderService.createConfirmedPaidOrder(
                        authentication.getName(),
                        request.timeSlotId(),
                        lines,
                        request.razorpayPaymentId(),
                        request.razorpayOrderId()
                ));
    }

    @PostMapping("/polls/{id}/vote")
    public ResponseEntity<PollResponse> castVote(@PathVariable Long id,
                                                 @Valid @RequestBody StudentVoteRequest request,
                                                 Authentication authentication) {
        return ResponseEntity.ok(pollService.castStudentVote(id, request.optionId(), authentication.getName()));
    }

    public record StudentOrderLineRequest(@NotNull Long dailyMenuItemId, @Min(1) int quantity) {}

    public record StudentOrderRequest(
            @NotNull Long timeSlotId,
            @NotEmpty List<@Valid StudentOrderLineRequest> items,
            String razorpayPaymentId,
            String razorpayOrderId
    ) {}

    public record StudentVoteRequest(@NotNull Long optionId) {}
}
