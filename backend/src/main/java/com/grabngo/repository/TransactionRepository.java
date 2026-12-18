package com.grabngo.repository;

import com.grabngo.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long>,
        JpaSpecificationExecutor<Transaction> {
    Optional<Transaction> findByInternalTransactionId(String internalTransactionId);
    Optional<Transaction> findByRazorpayOrderId(String razorpayOrderId);
    Optional<Transaction> findByRazorpayPaymentId(String razorpayPaymentId);
    Optional<Transaction> findFirstByOrderIdOrderByCreatedAtDesc(Long orderId);
}
