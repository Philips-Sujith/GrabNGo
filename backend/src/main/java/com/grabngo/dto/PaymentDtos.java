package com.grabngo.dto;

import com.grabngo.entity.OrderStatus;
import com.grabngo.entity.PaymentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public final class PaymentDtos {

    private PaymentDtos() {}

    public record CreatePaymentOrderRequest(
            @NotNull Long orderId
    ) {}

    public record CreatePaymentOrderResponse(
            Long orderId,
            String orderNumber,
            String razorpayOrderId,
            long amountInPaise,
            BigDecimal amount,
            String currency,
            String keyId,
            String studentName,
            String studentEmail,
            String studentPhone,
            String studentRegistrationNumber,
            boolean testSandboxFallback
    ) {}

    public record VerifyPaymentRequest(
            @NotNull Long orderId,
            @NotBlank String razorpayOrderId,
            @NotBlank String razorpayPaymentId,
            @NotBlank String razorpaySignature
    ) {}

    public record PaymentFailureRequest(
            @NotNull Long orderId,
            String razorpayOrderId,
            String reason
    ) {}

    public record PaymentStatusResponse(
            Long orderId,
            String orderNumber,
            OrderStatus orderStatus,
            PaymentStatus paymentStatus,
            String razorpayOrderId,
            String razorpayPaymentId,
            String internalTransactionId
    ) {}
}
