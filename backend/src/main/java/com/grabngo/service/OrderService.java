package com.grabngo.service;

import com.grabngo.dto.OrderDtos.OrderItemResponse;
import com.grabngo.dto.OrderDtos.OrderResponse;
import com.grabngo.dto.OrderDtos.PagedResponse;
import com.grabngo.entity.*;
import com.grabngo.entity.enums.*;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private static final DateTimeFormatter SLOT_TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a");
    private static final DateTimeFormatter TOKEN_DATE_FMT = DateTimeFormatter.ofPattern("ddMM");
    private static final long MAX_DAILY_TOKENS = 9999L;

    private final CanteenOrderRepository orderRepository;
    private final PaymentTransactionRepository transactionRepository;
    private final DailyOrderSequenceRepository sequenceRepository;
    private final StudentRepository studentRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final DailyMenuItemRepository dailyMenuItemRepository;
    private final SlotService slotService;
    private final Clock canteenClock;

    public OrderService(CanteenOrderRepository orderRepository,
                        PaymentTransactionRepository transactionRepository,
                        DailyOrderSequenceRepository sequenceRepository,
                        StudentRepository studentRepository,
                        TimeSlotRepository timeSlotRepository,
                        DailyMenuItemRepository dailyMenuItemRepository,
                        SlotService slotService,
                        Clock canteenClock) {
        this.orderRepository = orderRepository;
        this.transactionRepository = transactionRepository;
        this.sequenceRepository = sequenceRepository;
        this.studentRepository = studentRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.dailyMenuItemRepository = dailyMenuItemRepository;
        this.slotService = slotService;
        this.canteenClock = canteenClock;
    }

    @Transactional(readOnly = true)
    public PagedResponse<OrderResponse> getCurrentSlotOrders(Pageable pageable) {
        LocalDate today = LocalDate.now(canteenClock);
        LocalTime now = LocalTime.now(canteenClock);
        Page<CanteenOrder> page = orderRepository.findCurrentSlotOrders(today, now, pageable);
        return toPagedResponse(page);
    }

    @Transactional(readOnly = true)
    public PagedResponse<OrderResponse> getPreviousSlotOrders(Pageable pageable) {
        LocalDate today = LocalDate.now(canteenClock);
        LocalTime now = LocalTime.now(canteenClock);
        Page<CanteenOrder> page = orderRepository.findPreviousSlotOrders(today, now, pageable);
        return toPagedResponse(page);
    }

    @Transactional(readOnly = true)
    public PagedResponse<OrderResponse> getUpcomingSlotOrders(Pageable pageable) {
        LocalDate today = LocalDate.now(canteenClock);
        LocalTime now = LocalTime.now(canteenClock);
        Page<CanteenOrder> page = orderRepository.findUpcomingSlotOrders(today, now, pageable);
        return toPagedResponse(page);
    }

    @Transactional(readOnly = true)
    public PagedResponse<OrderResponse> getAllOrders(String search,
                                                     AdminOrderStatus status,
                                                     LocalDate orderDate,
                                                     Pageable pageable) {
        Specification<CanteenOrder> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("adminStatus"), status));
            }
            if (orderDate != null) {
                predicates.add(cb.equal(root.get("orderDate"), orderDate));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("dailyOrderId")), pattern),
                        cb.like(cb.lower(root.get("student").get("registrationNumber")), pattern),
                        cb.like(cb.lower(root.get("student").get("name")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return toPagedResponse(orderRepository.findAll(spec, pageable));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersBySlot(Long slotId) {
        return orderRepository.findByTimeSlotIdOrderByCreatedAtDesc(slotId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderByIdOrDailyId(String idOrDailyId) {
        CanteenOrder order = resolveOrder(idOrDailyId);
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> searchForVerification(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        return orderRepository.searchOrdersForVerification(query.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public OrderResponse markAsDelivered(Long orderId) {
        CanteenOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

        if (order.getAdminStatus() == AdminOrderStatus.DELIVERED) {
            throw new ApiException(HttpStatus.CONFLICT, "Order has already been marked as delivered");
        }
        if (order.getAdminStatus() == AdminOrderStatus.CANCELLED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cancelled order cannot be marked as delivered");
        }
        if (order.getPaymentStatus() != PaymentStatus.PAID) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only paid orders can be marked as delivered");
        }

        order.setAdminStatus(AdminOrderStatus.DELIVERED);
        order.setStudentStatus(StudentOrderStatus.RECEIVED);
        order.setDeliveredAt(LocalDateTime.now(canteenClock));
        return toResponse(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse cancelOrder(Long orderId, String reason) {
        CanteenOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

        if (order.getAdminStatus() == AdminOrderStatus.DELIVERED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Delivered orders cannot be cancelled");
        }
        if (order.getAdminStatus() == AdminOrderStatus.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "Order is already cancelled");
        }

        order.setAdminStatus(AdminOrderStatus.CANCELLED);
        order.setStudentStatus(StudentOrderStatus.CANCELLED);
        order.setCancelledAt(LocalDateTime.now(canteenClock));
        order.setCancellationReason(reason != null && !reason.isBlank() ? reason.trim() : "Cancelled by admin");

        // Release slot capacity only if counted and the slot hasn't expired
        LocalDate today = LocalDate.now(canteenClock);
        LocalTime now = LocalTime.now(canteenClock);
        TimeSlot slot = order.getTimeSlot();
        boolean slotNotExpired = slot.getSlotDate().isAfter(today)
                || (slot.getSlotDate().equals(today) && slot.getEndTime().isAfter(now));

        if (order.isSlotCapacityCounted() && slotNotExpired) {
            slotService.releaseSlotCapacity(slot.getId());
            order.setSlotCapacityCounted(false);
        }

        // Preserve payment history; mark refund pending separately rather than falsely marking refunded
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            order.setPaymentStatus(PaymentStatus.REFUND_PENDING);
        }

        return toResponse(orderRepository.save(order));
    }

    /**
     * Enforces automatic NOT_DELIVERED transition on the backend for any uncollected confirmed orders
     * whose assigned time slot has already ended.
     */
    @Transactional
    public int markExpiredOrdersAsNotDelivered() {
        LocalDate today = LocalDate.now(canteenClock);
        LocalTime now = LocalTime.now(canteenClock);
        List<CanteenOrder> expired = orderRepository.findExpiredUncollectedOrders(today, now);
        for (CanteenOrder order : expired) {
            order.setAdminStatus(AdminOrderStatus.NOT_DELIVERED);
            order.setStudentStatus(StudentOrderStatus.NOT_DELIVERED);
            orderRepository.save(order);
        }
        return expired.size();
    }

    /**
     * Releases expired unpaid pending-payment slot reservations and marks those orders CANCELLED / FAILED.
     */
    @Transactional
    public int releaseExpiredPendingReservations() {
        LocalDateTime now = LocalDateTime.now(canteenClock);
        List<CanteenOrder> expired = orderRepository.findExpiredPendingReservations(now);
        for (CanteenOrder order : expired) {
            order.setAdminStatus(AdminOrderStatus.CANCELLED);
            order.setStudentStatus(StudentOrderStatus.CANCELLED);
            order.setPaymentStatus(PaymentStatus.FAILED);
            order.setCancelledAt(now);
            order.setCancellationReason("Payment reservation expired");
            if (order.getTimeSlot() != null) {
                slotService.releasePendingSlotCapacity(order.getTimeSlot().getId());
            }
            orderRepository.save(order);
        }
        return expired.size();
    }

    /**
     * Shared atomic order creation entry point for the Student & Payment modules.
     */
    @Transactional
    public OrderResponse createConfirmedPaidOrder(String registrationNumber,
                                                  Long timeSlotId,
                                                  List<OrderLineInput> lines,
                                                  String razorpayPaymentId,
                                                  String razorpayOrderId) {
        if (lines == null || lines.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Order must contain at least one item");
        }

        Student student = studentRepository.findByRegistrationNumberAndActiveTrue(registrationNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));

        TimeSlot slot = timeSlotRepository.findById(timeSlotId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Time slot not found"));

        LocalDate today = LocalDate.now(canteenClock);
        LocalTime now = LocalTime.now(canteenClock);
        if (slot.getSlotDate().isBefore(today)
                || (slot.getSlotDate().equals(today) && !slot.getEndTime().isAfter(now))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot book an expired time slot");
        }

        // Atomic capacity enforcement (prevents > maxCapacity even under race conditions)
        slotService.reserveSlotCapacityAtomically(slot.getId());

        CanteenOrder order = new CanteenOrder();
        order.setOrderTokenId(generateUniqueDailyOrderId(today));
        order.setStudent(student);
        order.setTimeSlot(slot);
        order.setOrderDate(slot.getSlotDate());
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setAdminStatus(AdminOrderStatus.CONFIRMED);
        order.setStudentStatus(StudentOrderStatus.PLACED);
        order.setSlotCapacityCounted(true);

        BigDecimal total = BigDecimal.ZERO;
        for (OrderLineInput line : lines) {
            if (line.quantity() <= 0) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Item quantity must be at least 1");
            }
            DailyMenuItem menuItem = dailyMenuItemRepository.findById(line.dailyMenuItemId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Menu item not found"));

            if (!menuItem.isOrderableByStudent()) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        menuItem.getDishName() + " is currently marked " + menuItem.getAvailabilityStatus());
            }

            // Decrement quantity and enforce LOW_QUANTITY at 0 (never auto-FINISHED)
            int nextQty = Math.max(0, menuItem.getRemainingQuantity() - line.quantity());
            menuItem.setRemainingQuantity(nextQty);
            menuItem.syncAvailabilityWithQuantity();
            dailyMenuItemRepository.save(menuItem);

            OrderItem oi = new OrderItem();
            oi.setDish(menuItem.getDish());
            oi.setDailyMenuItem(menuItem);
            oi.setDishNameSnapshot(menuItem.getDishName());
            oi.setCategorySnapshot(menuItem.getCategory());
            // Always trust backend DB price, never frontend price
            oi.setUnitPriceAtOrder(menuItem.getPrice());
            oi.setQuantity(line.quantity());
            oi.setLineTotal(menuItem.getPrice().multiply(BigDecimal.valueOf(line.quantity())));
            order.addItem(oi);
            total = total.add(oi.getLineTotal());
        }

        order.setTotalAmount(total);
        CanteenOrder savedOrder = orderRepository.save(order);

        PaymentTransaction tx = new PaymentTransaction();
        tx.setTransactionReference("TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase());
        tx.setRazorpayOrderId(razorpayOrderId);
        tx.setRazorpayPaymentId(razorpayPaymentId);
        tx.setOrder(savedOrder);
        tx.setStudent(student);
        tx.setAmount(total);
        tx.setStatus(TransactionStatus.SUCCESS);
        tx.setPaymentMethod("RAZORPAY");
        tx.setTransactionTime(LocalDateTime.now(canteenClock));
        transactionRepository.save(tx);

        return toResponse(savedOrder);
    }

    @Transactional
    public String generateUniqueDailyOrderId(LocalDate orderDate) {
        sequenceRepository.initSequenceRowIfAbsent(orderDate);
        DailyOrderSequence seq = sequenceRepository.findBySeqDateForUpdate(orderDate)
                .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Could not initialize daily order sequence for " + orderDate));
        long next = seq.getLastNumber() + 1;
        if (next > MAX_DAILY_TOKENS) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Daily order token limit (9999) exceeded for " + orderDate);
        }
        seq.setLastNumber(next);
        sequenceRepository.save(seq);
        return String.format("%s%04d", orderDate.format(TOKEN_DATE_FMT), next);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getStudentOrders(String registrationNumber) {
        Student student = studentRepository.findByRegistrationNumberAndActiveTrue(registrationNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
        return orderRepository.findByStudentIdOrderByCreatedAtDesc(student.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    private CanteenOrder resolveOrder(String idOrToken) {
        if (idOrToken == null || idOrToken.isBlank()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Order not found");
        }
        String trimmed = idOrToken.trim();
        return orderRepository.findByDailyOrderIdIgnoreCase(trimmed)
                .or(() -> trimmed.matches("\\d+")
                        ? orderRepository.findById(Long.parseLong(trimmed))
                        : java.util.Optional.empty())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));
    }

    private PagedResponse<OrderResponse> toPagedResponse(Page<CanteenOrder> page) {
        return new PagedResponse<>(
                page.getContent().stream().map(this::toResponse).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }

    public OrderResponse toResponse(CanteenOrder order) {
        TimeSlot slot = order.getTimeSlot();
        String slotLabel = slot.getStartTime().format(SLOT_TIME_FMT) + " – " + slot.getEndTime().format(SLOT_TIME_FMT);

        var txOpt = transactionRepository.findTopByOrderIdOrderByTransactionTimeDesc(order.getId());
        String razorpayPaymentId = txOpt.map(PaymentTransaction::getRazorpayPaymentId).orElse(null);
        String txRef = txOpt.map(PaymentTransaction::getTransactionReference).orElse(null);

        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(oi -> new OrderItemResponse(
                        oi.getId(),
                        oi.getDish().getId(),
                        oi.getDishNameSnapshot(),
                        oi.getCategorySnapshot(),
                        oi.getUnitPriceAtOrder(),
                        oi.getQuantity(),
                        oi.getLineTotal()
                ))
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getDailyOrderId(),
                order.getStudent().getId(),
                order.getStudent().getName(),
                order.getStudent().getRegistrationNumber(),
                slot.getId(),
                order.getOrderDate(),
                slotLabel,
                slot.getStartTime(),
                slot.getEndTime(),
                order.getTotalAmount(),
                order.getPaymentStatus(),
                order.getAdminStatus(),
                order.getStudentStatus(),
                razorpayPaymentId,
                txRef,
                order.getDeliveredAt(),
                order.getCancelledAt(),
                order.getCancellationReason(),
                order.getCreatedAt(),
                itemResponses
        );
    }

    public record OrderLineInput(Long dailyMenuItemId, int quantity) {}
}
