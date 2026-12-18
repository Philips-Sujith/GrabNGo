package com.grabngo.service;

import com.grabngo.dto.AdminDtos.TransactionPageResponse;
import com.grabngo.dto.AdminDtos.TransactionResponse;
import com.grabngo.entity.Transaction;
import com.grabngo.entity.TransactionStatus;
import com.grabngo.repository.TransactionRepository;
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

    private final TransactionRepository transactionRepository;

    public TransactionService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @Transactional(readOnly = true)
    public TransactionPageResponse getTransactions(
            String search,
            TransactionStatus status,
            LocalDate fromDate,
            LocalDate toDate,
            Pageable pageable) {
        Specification<Transaction> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), fromDate.atStartOfDay()));
            }
            if (toDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), toDate.atTime(LocalTime.MAX)));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("internalTransactionId")), pattern),
                        cb.like(cb.lower(root.get("razorpayOrderId")), pattern),
                        cb.like(cb.lower(root.get("razorpayPaymentId")), pattern),
                        cb.like(cb.lower(root.get("studentRegistrationNumber")), pattern),
                        cb.like(cb.lower(root.get("studentName")), pattern),
                        cb.like(cb.lower(root.get("order").get("orderNumber")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Transaction> page = transactionRepository.findAll(spec, pageable);
        List<TransactionResponse> items = page.getContent().stream().map(this::toResponse).toList();
        BigDecimal totalSuccessful = transactionRepository.findAll(spec).stream()
                .filter(t -> t.getStatus() == TransactionStatus.SUCCESS)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new TransactionPageResponse(
                items,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast(),
                totalSuccessful
        );
    }

    private TransactionResponse toResponse(Transaction t) {
        String studentName = t.getStudentName() != null
                ? t.getStudentName()
                : (t.getOrder().getStudent() != null ? t.getOrder().getStudent().getName() : "");
        return new TransactionResponse(
                t.getId(),
                t.getInternalTransactionId(),
                t.getRazorpayOrderId(),
                t.getRazorpayPaymentId(),
                t.getOrder().getId(),
                t.getOrder().getOrderNumber(),
                t.getStudentRegistrationNumber(),
                studentName,
                t.getAmount(),
                t.getCreatedAt(),
                t.getStatus(),
                t.getPaymentMethod(),
                t.getFailureReason()
        );
    }
}
