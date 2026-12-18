package com.grabngo.service;

import com.grabngo.dto.PaymentDtos.*;
import com.grabngo.entity.*;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.OrderRepository;
import com.grabngo.repository.TimeSlotRepository;
import com.grabngo.repository.TransactionRepository;
import com.grabngo.repository.UserRepository;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class RazorpayPaymentService {

    private static final Logger log = LoggerFactory.getLogger(RazorpayPaymentService.class);
    private static final String PLACEHOLDER_KEY = "rzp_test_placeholder";

    private final OrderRepository orderRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    @Value("${app.razorpay.key-id}")
    private String keyId;

    @Value("${app.razorpay.key-secret}")
    private String keySecret;

    @Value("${app.razorpay.webhook-secret}")
    private String webhookSecret;

    public RazorpayPaymentService(
            OrderRepository orderRepository,
            TimeSlotRepository timeSlotRepository,
            TransactionRepository transactionRepository,
            UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public CreatePaymentOrderResponse createPaymentOrder(Long studentId, Long orderId) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "STUDENT_NOT_FOUND", "Student not found"));
        Order order = orderRepository.findByIdAndStudentId(orderId, student.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));

        if (order.getStatus() == OrderStatus.CONFIRMED && order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_PAID", "Order is already paid and confirmed.");
        }

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ORDER_CANCELLED",
                    "This order was cancelled or expired. Please place a new order.");
        }

        if (order.getReservationExpiresAt() != null && LocalDateTime.now().isAfter(order.getReservationExpiresAt())) {
            releaseOrderReservation(order, OrderStatus.CANCELLED, PaymentStatus.FAILED);
            throw new ApiException(HttpStatus.GONE, "RESERVATION_EXPIRED",
                    "Your slot reservation expired. Please choose an available slot and try again.");
        }

        long amountInPaise = order.getTotalAmount()
                .multiply(BigDecimal.valueOf(100))
                .longValueExact();

        boolean sandboxFallback = isPlaceholderCredentials();
        String razorpayOrderId = order.getRazorpayOrderId();

        if (razorpayOrderId == null || razorpayOrderId.isBlank()) {
            if (sandboxFallback) {
                razorpayOrderId = "order_sandbox_" + order.getOrderNumber() + "_"
                        + UUID.randomUUID().toString().substring(0, 8);
            } else {
                try {
                    RazorpayClient client = new RazorpayClient(keyId, keySecret);
                    JSONObject options = new JSONObject();
                    options.put("amount", amountInPaise);
                    options.put("currency", "INR");
                    options.put("receipt", order.getOrderNumber());
                    com.razorpay.Order rzpOrder = client.orders.create(options);
                    razorpayOrderId = rzpOrder.get("id");
                } catch (RazorpayException ex) {
                    log.error("Failed to create Razorpay order for {}", order.getOrderNumber(), ex);
                    throw new ApiException(HttpStatus.BAD_GATEWAY, "RAZORPAY_ERROR",
                            "Unable to initiate payment with Razorpay. Please try again.");
                }
            }

            order.setRazorpayOrderId(razorpayOrderId);
            orderRepository.save(order);

            transactionRepository.save(Transaction.builder()
                    .internalTransactionId("TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase())
                    .razorpayOrderId(razorpayOrderId)
                    .order(order)
                    .studentRegistrationNumber(student.getRegistrationNumber())
                    .studentName(student.getName())
                    .amount(order.getTotalAmount())
                    .status(TransactionStatus.INITIATED)
                    .paymentMethod("RAZORPAY")
                    .build());
        }

        return new CreatePaymentOrderResponse(
                order.getId(),
                order.getOrderNumber(),
                razorpayOrderId,
                amountInPaise,
                order.getTotalAmount(),
                "INR",
                keyId,
                student.getName(),
                student.getEmail(),
                student.getPhone(),
                student.getRegistrationNumber(),
                sandboxFallback
        );
    }

    @Transactional
    public PaymentStatusResponse verifyPayment(Long studentId, VerifyPaymentRequest request) {
        Order order = orderRepository.findByIdAndStudentId(request.orderId(), studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));

        if (order.getStatus() == OrderStatus.CONFIRMED && order.getPaymentStatus() == PaymentStatus.PAID) {
            Transaction existingTxn = transactionRepository
                    .findFirstByOrderIdOrderByCreatedAtDesc(order.getId())
                    .orElse(null);
            return new PaymentStatusResponse(
                    order.getId(),
                    order.getOrderNumber(),
                    order.getStatus(),
                    order.getPaymentStatus(),
                    order.getRazorpayOrderId(),
                    existingTxn != null ? existingTxn.getRazorpayPaymentId() : request.razorpayPaymentId(),
                    existingTxn != null ? existingTxn.getInternalTransactionId() : null
            );
        }

        if (!request.razorpayOrderId().equals(order.getRazorpayOrderId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ORDER_MISMATCH",
                    "Razorpay order ID does not match this order.");
        }

        boolean validSignature = verifySignature(
                request.razorpayOrderId(),
                request.razorpayPaymentId(),
                request.razorpaySignature()
        );

        if (!validSignature) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SIGNATURE",
                    "Payment signature verification failed.");
        }

        return confirmOrderPayment(order, request.razorpayOrderId(), request.razorpayPaymentId());
    }

    @Transactional
    public PaymentStatusResponse handlePaymentFailure(Long studentId, PaymentFailureRequest request) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "STUDENT_NOT_FOUND", "Student not found"));
        Order order = orderRepository.findByIdAndStudentId(request.orderId(), student.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));

        if (order.getStatus() == OrderStatus.CONFIRMED && order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_PAID", "Order is already confirmed.");
        }

        if (order.getStatus() == OrderStatus.PENDING_PAYMENT) {
            releaseOrderReservation(order, OrderStatus.CANCELLED, PaymentStatus.FAILED);
        }

        Transaction txn = transactionRepository.findFirstByOrderIdOrderByCreatedAtDesc(order.getId())
                .orElseGet(() -> Transaction.builder()
                        .internalTransactionId("TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase())
                        .razorpayOrderId(order.getRazorpayOrderId() != null ? order.getRazorpayOrderId() : "N/A")
                        .order(order)
                        .studentRegistrationNumber(student.getRegistrationNumber())
                        .studentName(student.getName())
                        .amount(order.getTotalAmount())
                        .paymentMethod("RAZORPAY")
                        .build());

        txn.setStatus(TransactionStatus.FAILED);
        txn.setFailureReason(request.reason());
        transactionRepository.save(txn);

        return new PaymentStatusResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getStatus(),
                order.getPaymentStatus(),
                order.getRazorpayOrderId(),
                txn.getRazorpayPaymentId(),
                txn.getInternalTransactionId()
        );
    }

    @Transactional
    public void handleWebhook(String payload, String signature) {
        if (signature == null || signature.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MISSING_SIGNATURE", "Missing webhook signature");
        }

        try {
            boolean valid = Utils.verifyWebhookSignature(payload, signature, webhookSecret);
            if (!valid) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_WEBHOOK_SIGNATURE",
                        "Invalid webhook signature");
            }
        } catch (RazorpayException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_WEBHOOK_SIGNATURE",
                    "Invalid webhook signature");
        }

        JSONObject event = new JSONObject(payload);
        String eventType = event.optString("event", "");
        if ("payment.captured".equals(eventType) || "order.paid".equals(eventType)) {
            JSONObject paymentEntity = event.getJSONObject("payload")
                    .getJSONObject("payment")
                    .getJSONObject("entity");
            String rzpOrderId = paymentEntity.getString("order_id");
            String rzpPaymentId = paymentEntity.getString("id");

            orderRepository.findByRazorpayOrderId(rzpOrderId).ifPresent(order -> {
                if (order.getStatus() != OrderStatus.CONFIRMED) {
                    confirmOrderPayment(order, rzpOrderId, rzpPaymentId);
                }
            });
        }
    }

    @Transactional(readOnly = true)
    public PaymentStatusResponse getPaymentStatus(Long studentId, Long orderId) {
        Order order = orderRepository.findByIdAndStudentId(orderId, studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));

        Transaction txn = transactionRepository.findFirstByOrderIdOrderByCreatedAtDesc(order.getId())
                .orElse(null);

        return new PaymentStatusResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getStatus(),
                order.getPaymentStatus(),
                order.getRazorpayOrderId(),
                txn != null ? txn.getRazorpayPaymentId() : null,
                txn != null ? txn.getInternalTransactionId() : null
        );
    }

    public boolean verifySignature(String razorpayOrderId, String razorpayPaymentId, String razorpaySignature) {
        try {
            String data = razorpayOrderId + "|" + razorpayPaymentId;
            String expected = hmacSha256Hex(data, keySecret);
            return MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.UTF_8),
                    razorpaySignature.getBytes(StandardCharsets.UTF_8)
            );
        } catch (Exception ex) {
            return false;
        }
    }

    private PaymentStatusResponse confirmOrderPayment(Order order, String rzpOrderId, String rzpPaymentId) {
        TimeSlot slot = timeSlotRepository.findByIdForUpdate(order.getTimeSlot().getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SLOT_NOT_FOUND", "Time slot not found"));

        if (order.getStatus() == OrderStatus.PENDING_PAYMENT) {
            slot.setReservedCount(Math.max(0, slot.getReservedCount() - 1));
            if (slot.getEnrolledCount() >= slot.getMaxCapacity()) {
                throw new ApiException(HttpStatus.CONFLICT, "SLOT_FULL", "Selected time slot is full.");
            }
            slot.setEnrolledCount(slot.getEnrolledCount() + 1);
            timeSlotRepository.save(slot);
        } else if (order.getStatus() == OrderStatus.CANCELLED) {
            if (slot.isFull()) {
                throw new ApiException(HttpStatus.CONFLICT, "SLOT_FULL",
                        "Slot filled after reservation expired. Payment cannot be confirmed for this slot.");
            }
            slot.setEnrolledCount(slot.getEnrolledCount() + 1);
            timeSlotRepository.save(slot);
        }

        Transaction txn = transactionRepository.findByRazorpayOrderId(rzpOrderId)
                .orElseGet(() -> Transaction.builder()
                        .internalTransactionId("TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase())
                        .razorpayOrderId(rzpOrderId)
                        .order(order)
                        .studentRegistrationNumber(order.getStudent().getRegistrationNumber())
                        .studentName(order.getStudent().getName())
                        .amount(order.getTotalAmount())
                        .paymentMethod("RAZORPAY")
                        .build());

        txn.setRazorpayPaymentId(rzpPaymentId);
        txn.setStatus(TransactionStatus.SUCCESS);
        Transaction savedTxn = transactionRepository.save(txn);

        order.setStatus(OrderStatus.CONFIRMED);
        order.setAdminStatus(AdminOrderStatus.CONFIRMED);
        order.setStudentStatus(StudentOrderStatus.CONFIRMED);
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setSlotCapacityCounted(true);
        order.setTransactionReference(savedTxn.getInternalTransactionId());
        order.setReservationExpiresAt(null);
        orderRepository.save(order);

        return new PaymentStatusResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getStatus(),
                order.getPaymentStatus(),
                rzpOrderId,
                rzpPaymentId,
                savedTxn.getInternalTransactionId()
        );
    }

    private void releaseOrderReservation(Order order, OrderStatus newStatus, PaymentStatus newPaymentStatus) {
        TimeSlot slot = timeSlotRepository.findByIdForUpdate(order.getTimeSlot().getId()).orElse(null);
        if (slot != null && order.getStatus() == OrderStatus.PENDING_PAYMENT) {
            slot.setReservedCount(Math.max(0, slot.getReservedCount() - 1));
            timeSlotRepository.save(slot);
        }
        order.setStatus(newStatus);
        order.setAdminStatus(AdminOrderStatus.CANCELLED);
        order.setStudentStatus(StudentOrderStatus.CANCELLED);
        order.setPaymentStatus(newPaymentStatus);
        order.setCancelledAt(LocalDateTime.now());
        order.setReservationExpiresAt(null);
        orderRepository.save(order);
    }

    private boolean isPlaceholderCredentials() {
        return keyId == null || keyId.isBlank() || PLACEHOLDER_KEY.equals(keyId);
    }

    public static String hmacSha256Hex(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKeySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        mac.init(secretKeySpec);
        byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hash);
    }
}
