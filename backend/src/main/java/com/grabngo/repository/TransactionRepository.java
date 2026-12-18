package com.grabngo.repository;

import com.grabngo.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    Optional<Transaction> findByRazorpayOrderId(String razorpayOrderId);
    Optional<Transaction> findByRazorpayPaymentId(String razorpayPaymentId);
    Optional<Transaction> findFirstByOrderIdOrderByCreatedAtDesc(Long orderId);
}
