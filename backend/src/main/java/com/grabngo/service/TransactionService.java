package com.grabngo.service;

import com.grabngo.dto.TransactionDtos.TransactionPageResponse;
import com.grabngo.dto.TransactionDtos.TransactionResponse;
import com.grabngo.entity.PaymentTransaction;
import com.grabngo.entity.enums.TransactionStatus;
import com.grabngo.repository.PaymentTransactionRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class TransactionService {

    private final PaymentTransactionRepository transactionRepository;

    public TransactionService(PaymentTransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @Transactional(readOnly = true)
    public TransactionPageResponse getTransactions(String search,
                                                   TransactionStatus status,
                                                   LocalDate fromDate,
                                                   LocalDate toDate,
                                                   Pageable pageable) {
        Specification<PaymentTransaction> spec = buildSpec(search, status, fromDate, toDate);
        Page<PaymentTransaction> page = transactionRepository.findAll(spec, pageable);

        // Compute total successful amount for the same date/search filter (across SUCCESS transactions)
        Specification<PaymentTransaction> successSpec = buildSpec(search, TransactionStatus.SUCCESS, fromDate, toDate);
        BigDecimal totalSuccessfulAmount;
        if (status != null && status != TransactionStatus.SUCCESS) {
            totalSuccessfulAmount = BigDecimal.ZERO;
        } else {
            totalSuccessfulAmount = transactionRepository.findAll(successSpec).stream()
                    .map(PaymentTransaction::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        List<TransactionResponse> rows = page.getContent().stream()
                .map(this::toResponse)
                .toList();

        return new TransactionPageResponse(
                rows,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast(),
                totalSuccessfulAmount
        );
    }

    private Specification<PaymentTransaction> buildSpec(String search,
                                                        TransactionStatus status,
                                                        LocalDate fromDate,
                                                        LocalDate toDate) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("transactionTime"), fromDate.atStartOfDay()));
            }
            if (toDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("transactionTime"), toDate.atTime(LocalTime.MAX)));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("transactionReference")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("razorpayPaymentId"), "")), pattern),
                        cb.like(cb.lower(root.get("order").get("dailyOrderId")), pattern),
                        cb.like(cb.lower(root.get("student").get("registrationNumber")), pattern),
                        cb.like(cb.lower(root.get("student").get("name")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    public TransactionResponse toResponse(PaymentTransaction tx) {
        return new TransactionResponse(
                tx.getId(),
                tx.getTransactionReference(),
                tx.getRazorpayOrderId(),
                tx.getRazorpayPaymentId(),
                tx.getOrder().getId(),
                tx.getOrder().getDailyOrderId(),
                tx.getStudent().getRegistrationNumber(),
                tx.getStudent().getName(),
                tx.getAmount(),
                tx.getTransactionTime(),
                tx.getStatus(),
                tx.getPaymentMethod(),
                tx.getFailureReason()
        );
    }
}
