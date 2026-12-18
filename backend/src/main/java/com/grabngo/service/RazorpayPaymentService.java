package com.grabngo.service;

import com.grabngo.dto.PaymentDtos.*;
import com.grabngo.entity.*;
import com.grabngo.entity.enums.*;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.CanteenOrderRepository;
import com.grabngo.repository.DailyMenuItemRepository;
import com.grabngo.repository.PaymentTransactionRepository;
import com.grabngo.repository.StudentRepository;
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
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class RazorpayPaymentService {

    private static final Logger log = LoggerFactory.getLogger(RazorpayPaymentService.class);
    private static final String PLACEHOLDER_KEY = "rzp_test_placeholder";

    private final CanteenOrderRepository orderRepository;
    private final StudentRepository studentRepository;
    private final PaymentTransactionRepository transactionRepository;
    private final DailyMenuItemRepository dailyMenuItemRepository;
    private final SlotService slotService;
    private final Clock canteenClock;

    @Value("${app.razorpay.key-id:rzp_test_placeholder}")
    private String keyId;

    @Value("${app.razorpay.key-secret:rzp_test_secret_placeholder}")
    private String keySecret;

    @Value("${app.razorpay.webhook-secret:rzp_webhook_secret_placeholder}")
    private String webhookSecret;

    public RazorpayPaymentService(
            CanteenOrderRepository orderRepository,
            StudentRepository studentRepository,
            PaymentTransactionRepository transactionRepository,
            DailyMenuItemRepository dailyMenuItemRepository,
            SlotService slotService,
            Clock canteenClock) {
        this.orderRepository = orderRepository;
        this.studentRepository = studentRepository;
        this.transactionRepository = transactionRepository;
        this.dailyMenuItemRepository = dailyMenuItemRepository;
        this.slotService = slotService;
        this.canteenClock = canteenClock;
    }

    @Transactional
    public CreatePaymentOrderResponse createPaymentOrder(String registrationNumber, Long orderId) {
        Student student = studentRepository.findByRegistrationNumberIgnoreCaseAndActiveTrue(registrationNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));

        CanteenOrder order = orderRepository.findByIdAndStudentId(orderId, student.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

        if (order.getAdminStatus() == AdminOrderStatus.CONFIRMED && order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new ApiException(HttpStatus.CONFLICT, "Order is already paid and confirmed.");
        }
        if (order.getAdminStatus() == AdminOrderStatus.CANCELLED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This order was cancelled or expired. Please place a new order.");
        }
        if (order.getReservationExpiresAt() != null
                && LocalDateTime.now(canteenClock).isAfter(order.getReservationExpiresAt())) {
            releaseOrderReservation(order, "Payment reservation expired");
            throw new ApiException(HttpStatus.GONE, "Your slot reservation expired. Please choose an available slot and try again.");
        }

        long amountInPaise = order.getTotalAmount().multiply(BigDecimal.valueOf(100)).longValueExact();
        boolean sandboxFallback = isPlaceholderCredentials();
        String razorpayOrderId = order.getRazorpayOrderId();

        if (razorpayOrderId == null || razorpayOrderId.isBlank()) {
            if (sandboxFallback) {
                razorpayOrderId = "order_sandbox_" + order.getDailyOrderId() + "_"
                        + UUID.randomUUID().toString().substring(0, 8);
            } else {
                try {
                    RazorpayClient client = new RazorpayClient(keyId, keySecret);
                    JSONObject options = new JSONObject();
                    options.put("amount", amountInPaise);
                    options.put("currency", "INR");
                    options.put("receipt", order.getDailyOrderId());
                    com.razorpay.Order rzpOrder = client.orders.create(options);
                    razorpayOrderId = rzpOrder.get("id");
                } catch (RazorpayException ex) {
                    log.error("Failed to create Razorpay order for {}", order.getDailyOrderId(), ex);
                    throw new ApiException(HttpStatus.BAD_GATEWAY,
                            "Unable to initiate payment with Razorpay. Please try again.");
                }
            }

            order.setRazorpayOrderId(razorpayOrderId);
            orderRepository.save(order);

            PaymentTransaction tx = new PaymentTransaction();
            tx.setTransactionReference("TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase());
            tx.setRazorpayOrderId(razorpayOrderId);
            tx.setOrder(order);
            tx.setStudent(student);
            tx.setAmount(order.getTotalAmount());
            tx.setStatus(TransactionStatus.PENDING);
            tx.setPaymentMethod("RAZORPAY");
            tx.setTransactionTime(LocalDateTime.now(canteenClock));
            transactionRepository.save(tx);
        }

        return new CreatePaymentOrderResponse(
                order.getId(),
                order.getDailyOrderId(),
                razorpayOrderId,
                amountInPaise,
                order.getTotalAmount(),
                "INR",
                keyId,
                student.getName(),
                student.getEmail(),
                student.getMobileNumber(),
                student.getRegistrationNumber(),
                sandboxFallback
        );
    }

    @Transactional
    public PaymentStatusResponse verifyPayment(String registrationNumber, VerifyPaymentRequest request) {
        Student student = studentRepository.findByRegistrationNumberIgnoreCaseAndActiveTrue(registrationNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));

        CanteenOrder order = orderRepository.findByIdAndStudentId(request.orderId(), student.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

        if (order.getAdminStatus() == AdminOrderStatus.CONFIRMED && order.getPaymentStatus() == PaymentStatus.PAID) {
            PaymentTransaction existing = transactionRepository
                    .findTopByOrderIdOrderByTransactionTimeDesc(order.getId())
                    .orElse(null);
            return new PaymentStatusResponse(
                    order.getId(),
                    order.getDailyOrderId(),
                    order.getAdminStatus(),
                    order.getPaymentStatus(),
                    order.getRazorpayOrderId(),
                    existing != null ? existing.getRazorpayPaymentId() : request.razorpayPaymentId(),
                    existing != null ? existing.getTransactionReference() : null
            );
        }

        if (!request.razorpayOrderId().equals(order.getRazorpayOrderId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Razorpay order ID does not match this order.");
        }

        if (!verifySignature(request.razorpayOrderId(), request.razorpayPaymentId(), request.razorpaySignature())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Payment signature verification failed.");
        }

        return confirmOrderPayment(order, request.razorpayOrderId(), request.razorpayPaymentId());
    }

    @Transactional
    public PaymentStatusResponse handlePaymentFailure(String registrationNumber, PaymentFailureRequest request) {
        Student student = studentRepository.findByRegistrationNumberIgnoreCaseAndActiveTrue(registrationNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));

        CanteenOrder order = orderRepository.findByIdAndStudentId(request.orderId(), student.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

        if (order.getPaymentStatus() != PaymentStatus.PAID) {
            releaseOrderReservation(order, request.reason() != null ? request.reason() : "Payment failed");
            transactionRepository.findTopByOrderIdOrderByTransactionTimeDesc(order.getId())
                    .ifPresent(tx -> {
                        tx.setStatus(TransactionStatus.FAILED);
                        tx.setFailureReason(request.reason());
                        transactionRepository.save(tx);
                    });
        }

        PaymentTransaction latest = transactionRepository.findTopByOrderIdOrderByTransactionTimeDesc(order.getId()).orElse(null);
        return new PaymentStatusResponse(
                order.getId(),
                order.getDailyOrderId(),
                order.getAdminStatus(),
                order.getPaymentStatus(),
                order.getRazorpayOrderId(),
                latest != null ? latest.getRazorpayPaymentId() : null,
                latest != null ? latest.getTransactionReference() : null
        );
    }

    @Transactional(readOnly = true)
    public PaymentStatusResponse getPaymentStatus(String registrationNumber, Long orderId) {
        Student student = studentRepository.findByRegistrationNumberIgnoreCaseAndActiveTrue(registrationNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));

        CanteenOrder order = orderRepository.findByIdAndStudentId(orderId, student.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

        PaymentTransaction latest = transactionRepository.findTopByOrderIdOrderByTransactionTimeDesc(order.getId()).orElse(null);
        return new PaymentStatusResponse(
                order.getId(),
                order.getDailyOrderId(),
                order.getAdminStatus(),
                order.getPaymentStatus(),
                order.getRazorpayOrderId(),
                latest != null ? latest.getRazorpayPaymentId() : null,
                latest != null ? latest.getTransactionReference() : null
        );
    }

    @Transactional
    public void handleWebhook(String payload, String signature) {
        if (signature == null || webhookSecret == null || webhookSecret.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Missing webhook signature");
        }
        try {
            if (!Utils.verifyWebhookSignature(payload, signature, webhookSecret)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid webhook signature");
            }
            JSONObject event = new JSONObject(payload);
            if ("payment.captured".equals(event.optString("event"))) {
                JSONObject paymentEntity = event.getJSONObject("payload")
                        .getJSONObject("payment")
                        .getJSONObject("entity");
                String rzpOrderId = paymentEntity.optString("order_id");
                String rzpPaymentId = paymentEntity.optString("id");
                if (!rzpOrderId.isBlank()) {
                    orderRepository.findAll().stream()
                            .filter(o -> rzpOrderId.equals(o.getRazorpayOrderId()))
                            .findFirst()
                            .ifPresent(o -> confirmOrderPayment(o, rzpOrderId, rzpPaymentId));
                }
            }
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid webhook payload");
        }
    }

    private PaymentStatusResponse confirmOrderPayment(CanteenOrder order, String rzpOrderId, String rzpPaymentId) {
        if (order.getPaymentStatus() != PaymentStatus.PAID) {
            order.setPaymentStatus(PaymentStatus.PAID);
            order.setAdminStatus(AdminOrderStatus.CONFIRMED);
            order.setStudentStatus(StudentOrderStatus.PLACED);
            order.setReservationExpiresAt(null);

            if (!order.isSlotCapacityCounted() && order.getTimeSlot() != null) {
                slotService.promoteReservedSlotToEnrolled(order.getTimeSlot().getId());
                order.setSlotCapacityCounted(true);
            }

            for (OrderItem oi : order.getItems()) {
                if (oi.getDailyMenuItem() != null) {
                    DailyMenuItem dmi = oi.getDailyMenuItem();
                    int nextQty = Math.max(0, dmi.getRemainingQuantity() - oi.getQuantity());
                    dmi.setRemainingQuantity(nextQty);
                    dmi.syncAvailabilityWithQuantity();
                    dailyMenuItemRepository.save(dmi);
                }
            }
            orderRepository.save(order);
        }

        PaymentTransaction tx = transactionRepository.findTopByOrderIdOrderByTransactionTimeDesc(order.getId())
                .orElseGet(() -> {
                    PaymentTransaction created = new PaymentTransaction();
                    created.setTransactionReference("TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase());
                    created.setOrder(order);
                    created.setStudent(order.getStudent());
                    created.setAmount(order.getTotalAmount());
                    created.setPaymentMethod("RAZORPAY");
                    return created;
                });
        tx.setRazorpayOrderId(rzpOrderId);
        tx.setRazorpayPaymentId(rzpPaymentId);
        tx.setStatus(TransactionStatus.SUCCESS);
        tx.setTransactionTime(LocalDateTime.now(canteenClock));
        tx = transactionRepository.save(tx);

        return new PaymentStatusResponse(
                order.getId(),
                order.getDailyOrderId(),
                order.getAdminStatus(),
                order.getPaymentStatus(),
                order.getRazorpayOrderId(),
                tx.getRazorpayPaymentId(),
                tx.getTransactionReference()
        );
    }

    private void releaseOrderReservation(CanteenOrder order, String reason) {
        if (order.getAdminStatus() == AdminOrderStatus.CANCELLED) {
            return;
        }
        order.setAdminStatus(AdminOrderStatus.CANCELLED);
        order.setStudentStatus(StudentOrderStatus.CANCELLED);
        order.setPaymentStatus(PaymentStatus.FAILED);
        order.setCancelledAt(LocalDateTime.now(canteenClock));
        order.setCancellationReason(reason);
        if (order.getTimeSlot() != null) {
            slotService.releasePendingSlotCapacity(order.getTimeSlot().getId());
        }
        orderRepository.save(order);
    }

    private boolean verifySignature(String orderId, String paymentId, String signature) {
        try {
            Mac sha256Hmac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            sha256Hmac.init(secretKey);
            byte[] hash = sha256Hmac.doFinal((orderId + "|" + paymentId).getBytes(StandardCharsets.UTF_8));
            String expected = HexFormat.of().formatHex(hash);
            return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), signature.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            return false;
        }
    }

    private boolean isPlaceholderCredentials() {
        return keyId == null || keyId.isBlank() || PLACEHOLDER_KEY.equals(keyId)
                || keySecret == null || keySecret.isBlank() || "rzp_test_secret_placeholder".equals(keySecret);
    }
}
