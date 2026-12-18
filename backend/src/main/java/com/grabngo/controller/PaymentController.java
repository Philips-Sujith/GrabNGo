package com.grabngo.controller;

import com.grabngo.dto.PaymentDtos.*;
import com.grabngo.service.RazorpayPaymentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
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
    public ResponseEntity<CreatePaymentOrderResponse> createOrder(
            Authentication authentication,
            @Valid @RequestBody CreatePaymentOrderRequest request) {
        return ResponseEntity.ok(paymentService.createPaymentOrder(authentication.getName(), request.orderId()));
    }

    @PostMapping("/verify")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<PaymentStatusResponse> verifyPayment(
            Authentication authentication,
            @Valid @RequestBody VerifyPaymentRequest request) {
        return ResponseEntity.ok(paymentService.verifyPayment(authentication.getName(), request));
    }

    @PostMapping("/fail")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<PaymentStatusResponse> reportFailure(
            Authentication authentication,
            @Valid @RequestBody PaymentFailureRequest request) {
        return ResponseEntity.ok(paymentService.handlePaymentFailure(authentication.getName(), request));
    }

    @GetMapping("/{orderId}/status")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<PaymentStatusResponse> getStatus(
            Authentication authentication,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(paymentService.getPaymentStatus(authentication.getName(), orderId));
    }

    @PostMapping("/webhook")
    public ResponseEntity<Void> handleWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        paymentService.handleWebhook(payload, signature);
        return ResponseEntity.ok().build();
    }
}
