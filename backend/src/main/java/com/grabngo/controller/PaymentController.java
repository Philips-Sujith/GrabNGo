package com.grabngo.controller;

import com.grabngo.dto.PaymentDtos.*;
import com.grabngo.security.AuthPrincipal;
import com.grabngo.service.RazorpayPaymentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final RazorpayPaymentService paymentService;

    public PaymentController(RazorpayPaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/create-order")
    @PreAuthorize("hasRole('STUDENT')")
    public CreatePaymentOrderResponse createOrder(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody CreatePaymentOrderRequest request) {
        return paymentService.createPaymentOrder(principal.getUserId(), request.orderId());
    }

    @PostMapping("/verify")
    @PreAuthorize("hasRole('STUDENT')")
    public PaymentStatusResponse verifyPayment(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody VerifyPaymentRequest request) {
        return paymentService.verifyPayment(principal.getUserId(), request);
    }

    @PostMapping("/fail")
    @PreAuthorize("hasRole('STUDENT')")
    public PaymentStatusResponse reportFailure(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody PaymentFailureRequest request) {
        return paymentService.handlePaymentFailure(principal.getUserId(), request);
    }

    @GetMapping("/{orderId}/status")
    @PreAuthorize("hasRole('STUDENT')")
    public PaymentStatusResponse getStatus(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long orderId) {
        return paymentService.getPaymentStatus(principal.getUserId(), orderId);
    }

    @PostMapping("/webhook")
    public ResponseEntity<Void> handleWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        paymentService.handleWebhook(payload, signature);
        return ResponseEntity.ok().build();
    }
}
