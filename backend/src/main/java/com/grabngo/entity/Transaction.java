package com.grabngo.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "internal_transaction_id", nullable = false, unique = true, length = 64)
    private String internalTransactionId;

    @Column(name = "razorpay_order_id", nullable = false, length = 100)
    private String razorpayOrderId;

    @Column(name = "razorpay_payment_id", length = 100)
    private String razorpayPaymentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "student_registration_number", nullable = false, length = 50)
    private String studentRegistrationNumber;

    @Column(name = "student_name", length = 120)
    private String studentName;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionStatus status;

    @Column(name = "payment_method", length = 40)
    private String paymentMethod = "RAZORPAY";

    @Column(name = "failure_reason", length = 300)
    private String failureReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Transaction() {}

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (paymentMethod == null) paymentMethod = "RAZORPAY";
    }

    public static Builder builder() { return new Builder(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getInternalTransactionId() { return internalTransactionId; }
    public void setInternalTransactionId(String internalTransactionId) { this.internalTransactionId = internalTransactionId; }
    public String getRazorpayOrderId() { return razorpayOrderId; }
    public void setRazorpayOrderId(String razorpayOrderId) { this.razorpayOrderId = razorpayOrderId; }
    public String getRazorpayPaymentId() { return razorpayPaymentId; }
    public void setRazorpayPaymentId(String razorpayPaymentId) { this.razorpayPaymentId = razorpayPaymentId; }
    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }
    public String getStudentRegistrationNumber() { return studentRegistrationNumber; }
    public void setStudentRegistrationNumber(String studentRegistrationNumber) { this.studentRegistrationNumber = studentRegistrationNumber; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public TransactionStatus getStatus() { return status; }
    public void setStatus(TransactionStatus status) { this.status = status; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public static class Builder {
        private final Transaction t = new Transaction();
        public Builder internalTransactionId(String v) { t.internalTransactionId = v; return this; }
        public Builder razorpayOrderId(String v) { t.razorpayOrderId = v; return this; }
        public Builder razorpayPaymentId(String v) { t.razorpayPaymentId = v; return this; }
        public Builder order(Order v) { t.order = v; return this; }
        public Builder studentRegistrationNumber(String v) { t.studentRegistrationNumber = v; return this; }
        public Builder studentName(String v) { t.studentName = v; return this; }
        public Builder amount(BigDecimal v) { t.amount = v; return this; }
        public Builder status(TransactionStatus v) { t.status = v; return this; }
        public Builder paymentMethod(String v) { t.paymentMethod = v; return this; }
        public Builder failureReason(String v) { t.failureReason = v; return this; }
        public Transaction build() { return t; }
    }
}
