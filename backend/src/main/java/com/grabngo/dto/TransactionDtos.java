package com.grabngo.dto;

import com.grabngo.entity.enums.TransactionStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class TransactionDtos {
    private TransactionDtos() {}

    public record TransactionResponse(
            Long id,
            String transactionReference,
            String razorpayOrderId,
            String razorpayPaymentId,
            Long orderId,
            String orderTokenId,
            String studentRegistrationNumber,
            String studentName,
            BigDecimal amount,
            LocalDateTime transactionTime,
            TransactionStatus status,
            String paymentMethod,
            String failureReason
    ) {}

    public record TransactionPageResponse(
            List<TransactionResponse> content,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean last,
            BigDecimal totalSuccessfulAmount
    ) {}
}
