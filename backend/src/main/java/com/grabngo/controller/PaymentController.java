package com.grabngo.controller;

import com.grabngo.dto.PaymentDtos.*;
import com.grabngo.entity.User;
import com.grabngo.service.RazorpayPaymentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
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
    public CreatePaymentOrderResponse createOrder(
            @AuthenticationPrincipal User student,
            @Valid @RequestBody CreatePaymentOrderRequest request) {
        return paymentService.createPaymentOrder(student, request.orderId());
    }

    @PostMapping("/verify")
    public PaymentStatusResponse verifyPayment(
            @AuthenticationPrincipal User student,
            @Valid @RequestBody VerifyPaymentRequest request) {
        return paymentService.verifyPayment(student, request);
    }

    @PostMapping("/fail")
    public PaymentStatusResponse reportFailure(
            @AuthenticationPrincipal User student,
            @Valid @RequestBody PaymentFailureRequest request) {
        return paymentService.handlePaymentFailure(student, request);
    }

    @GetMapping("/{orderId}/status")
    public PaymentStatusResponse getStatus(
            @AuthenticationPrincipal User student,
            @PathVariable Long orderId) {
        return paymentService.getPaymentStatus(student, orderId);
    }

    @PostMapping("/webhook")
    public ResponseEntity<Void> handleWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        paymentService.handleWebhook(payload, signature);
        return ResponseEntity.ok().build();
    }
}
