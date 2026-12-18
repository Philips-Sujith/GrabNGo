package com.grabngo.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "orders",
    uniqueConstraints = @UniqueConstraint(columnNames = {"order_date", "order_number"})
)
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_number", nullable = false, length = 20)
    private String orderNumber;

    @Column(name = "order_date", nullable = false)
    private LocalDate orderDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "time_slot_id", nullable = false)
    private TimeSlot timeSlot;

    @Column(name = "slot_label", length = 60)
    private String slotLabel;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus status = OrderStatus.PENDING_PAYMENT;

    @Enumerated(EnumType.STRING)
    @Column(name = "admin_status", length = 25)
    private AdminOrderStatus adminStatus = AdminOrderStatus.CONFIRMED;

    @Enumerated(EnumType.STRING)
    @Column(name = "student_status", length = 25)
    private StudentOrderStatus studentStatus = StudentOrderStatus.PLACED;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @Column(name = "razorpay_order_id", length = 100)
    private String razorpayOrderId;

    @Column(name = "transaction_reference", length = 120)
    private String transactionReference;

    @Column(name = "slot_capacity_counted")
    private Boolean slotCapacityCounted = false;

    @Column(name = "reservation_expires_at")
    private LocalDateTime reservationExpiresAt;

    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Column(name = "cancellation_reason", length = 300)
    private String cancellationReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    public Order() {}

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
        if (slotCapacityCounted == null) slotCapacityCounted = false;
    }

    @PreUpdate
    void onUpdate() { updatedAt = LocalDateTime.now(); }

    public void addItem(OrderItem item) {
        item.setOrder(this);
        this.items.add(item);
    }

    public static Builder builder() { return new Builder(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
    public LocalDate getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDate orderDate) { this.orderDate = orderDate; }
    public User getStudent() { return student; }
    public void setStudent(User student) { this.student = student; }
    public TimeSlot getTimeSlot() { return timeSlot; }
    public void setTimeSlot(TimeSlot timeSlot) { this.timeSlot = timeSlot; }
    public String getSlotLabel() { return slotLabel; }
    public void setSlotLabel(String slotLabel) { this.slotLabel = slotLabel; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public AdminOrderStatus getAdminStatus() {
        if (adminStatus != null) return adminStatus;
        return switch (status) {
            case DELIVERED -> AdminOrderStatus.DELIVERED;
            case NOT_DELIVERED -> AdminOrderStatus.NOT_DELIVERED;
            case CANCELLED -> AdminOrderStatus.CANCELLED;
            default -> AdminOrderStatus.CONFIRMED;
        };
    }
    public void setAdminStatus(AdminOrderStatus adminStatus) { this.adminStatus = adminStatus; }
    public StudentOrderStatus getStudentStatus() {
        if (studentStatus != null) return studentStatus;
        return switch (status) {
            case PENDING_PAYMENT -> StudentOrderStatus.PLACED;
            case CONFIRMED -> StudentOrderStatus.CONFIRMED;
            case DELIVERED -> StudentOrderStatus.RECEIVED;
            case NOT_DELIVERED -> StudentOrderStatus.NOT_DELIVERED;
            case CANCELLED -> StudentOrderStatus.CANCELLED;
        };
    }
    public void setStudentStatus(StudentOrderStatus studentStatus) { this.studentStatus = studentStatus; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }
    public String getRazorpayOrderId() { return razorpayOrderId; }
    public void setRazorpayOrderId(String razorpayOrderId) { this.razorpayOrderId = razorpayOrderId; }
    public String getTransactionReference() { return transactionReference; }
    public void setTransactionReference(String transactionReference) { this.transactionReference = transactionReference; }
    public boolean isSlotCapacityCounted() { return Boolean.TRUE.equals(slotCapacityCounted); }
    public void setSlotCapacityCounted(boolean slotCapacityCounted) { this.slotCapacityCounted = slotCapacityCounted; }
    public LocalDateTime getReservationExpiresAt() { return reservationExpiresAt; }
    public void setReservationExpiresAt(LocalDateTime reservationExpiresAt) { this.reservationExpiresAt = reservationExpiresAt; }
    public LocalDateTime getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(LocalDateTime deliveredAt) { this.deliveredAt = deliveredAt; }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }
    public String getCancellationReason() { return cancellationReason; }
    public void setCancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }

    public static class Builder {
        private final Order o = new Order();
        public Builder orderNumber(String v) { o.orderNumber = v; return this; }
        public Builder orderDate(LocalDate v) { o.orderDate = v; return this; }
        public Builder student(User v) { o.student = v; return this; }
        public Builder timeSlot(TimeSlot v) { o.timeSlot = v; return this; }
        public Builder slotLabel(String v) { o.slotLabel = v; return this; }
        public Builder totalAmount(BigDecimal v) { o.totalAmount = v; return this; }
        public Builder status(OrderStatus v) { o.status = v; return this; }
        public Builder adminStatus(AdminOrderStatus v) { o.adminStatus = v; return this; }
        public Builder studentStatus(StudentOrderStatus v) { o.studentStatus = v; return this; }
        public Builder paymentStatus(PaymentStatus v) { o.paymentStatus = v; return this; }
        public Builder razorpayOrderId(String v) { o.razorpayOrderId = v; return this; }
        public Builder transactionReference(String v) { o.transactionReference = v; return this; }
        public Builder slotCapacityCounted(boolean v) { o.slotCapacityCounted = v; return this; }
        public Builder reservationExpiresAt(LocalDateTime v) { o.reservationExpiresAt = v; return this; }
        public Order build() { return o; }
    }
}
