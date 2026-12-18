package com.grabngo.service;

import com.grabngo.dto.AdminDtos.*;
import com.grabngo.entity.*;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.OrderRepository;
import com.grabngo.repository.TimeSlotRepository;
import com.grabngo.repository.TransactionRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class OrderService {

    private static final DateTimeFormatter SLOT_TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a");

    private final OrderRepository orderRepository;
    private final TransactionRepository transactionRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final SlotService slotService;
    private final Clock canteenClock;

    public OrderService(
            OrderRepository orderRepository,
            TransactionRepository transactionRepository,
            TimeSlotRepository timeSlotRepository,
            SlotService slotService,
            Clock canteenClock) {
        this.orderRepository = orderRepository;
        this.transactionRepository = transactionRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.slotService = slotService;
        this.canteenClock = canteenClock;
    }

    @Transactional(readOnly = true)
    public PagedResponse<AdminOrderResponse> getCurrentSlotOrders(Pageable pageable) {
        LocalDate today = LocalDate.now(canteenClock);
        LocalTime now = LocalTime.now(canteenClock);
        LocalDateTime nowDt = LocalDateTime.now(canteenClock);
        return toPagedResponse(orderRepository.findCurrentSlotOrders(today, now, nowDt, pageable));
    }

    @Transactional(readOnly = true)
    public PagedResponse<AdminOrderResponse> getPreviousSlotOrders(Pageable pageable) {
        LocalDate today = LocalDate.now(canteenClock);
        LocalTime now = LocalTime.now(canteenClock);
        return toPagedResponse(orderRepository.findPreviousSlotOrders(today, now, pageable));
    }

    @Transactional(readOnly = true)
    public PagedResponse<AdminOrderResponse> getUpcomingSlotOrders(Pageable pageable) {
        LocalDate today = LocalDate.now(canteenClock);
        LocalTime now = LocalTime.now(canteenClock);
        LocalDateTime nowDt = LocalDateTime.now(canteenClock);
        return toPagedResponse(orderRepository.findUpcomingSlotOrders(today, now, nowDt, pageable));
    }

    @Transactional(readOnly = true)
    public PagedResponse<AdminOrderResponse> getAllOrders(
            String search,
            AdminOrderStatus status,
            LocalDate orderDate,
            Pageable pageable) {
        Specification<Order> spec = (root, query, cb) -> {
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
                        cb.like(cb.lower(root.get("orderNumber")), pattern),
                        cb.like(cb.lower(root.get("student").get("registrationNumber")), pattern),
                        cb.like(cb.lower(root.get("student").get("name")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return toPagedResponse(orderRepository.findAll(spec, pageable));
    }

    @Transactional(readOnly = true)
    public List<AdminOrderResponse> getOrdersBySlot(Long slotId) {
        LocalDateTime now = LocalDateTime.now(canteenClock);
        return orderRepository.findActiveOrdersBySlotId(slotId, now).stream()
                .map(this::toAdminResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminOrderResponse getOrderByIdOrDailyId(String idOrDailyId) {
        Order order;
        if (idOrDailyId != null && idOrDailyId.matches("\\d+") && idOrDailyId.length() < 8) {
            order = orderRepository.findById(Long.parseLong(idOrDailyId))
                    .orElseGet(() -> orderRepository.findByOrderNumberIgnoreCase(idOrDailyId)
                            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found")));
        } else {
            order = orderRepository.findByOrderNumberIgnoreCase(idOrDailyId != null ? idOrDailyId.trim() : "")
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));
        }
        return toAdminResponse(order);
    }

    @Transactional(readOnly = true)
    public List<AdminOrderResponse> searchForVerification(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        return orderRepository.searchOrdersForVerification(query.trim()).stream()
                .map(this::toAdminResponse)
                .toList();
    }

    @Transactional
    public AdminOrderResponse markAsDelivered(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));

        if (order.getStatus() == OrderStatus.DELIVERED || order.getAdminStatus() == AdminOrderStatus.DELIVERED) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_DELIVERED", "Order has already been marked as delivered");
        }
        if (order.getStatus() == OrderStatus.CANCELLED || order.getAdminStatus() == AdminOrderStatus.CANCELLED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ORDER_CANCELLED", "Cancelled order cannot be marked as delivered");
        }
        if (order.getPaymentStatus() != PaymentStatus.PAID) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ORDER_UNPAID", "Only paid orders can be marked as delivered");
        }

        order.setStatus(OrderStatus.DELIVERED);
        order.setAdminStatus(AdminOrderStatus.DELIVERED);
        order.setStudentStatus(StudentOrderStatus.RECEIVED);
        order.setDeliveredAt(LocalDateTime.now(canteenClock));
        return toAdminResponse(orderRepository.save(order));
    }

    @Transactional
    public AdminOrderResponse cancelOrder(Long orderId, String reason) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));

        if (order.getStatus() == OrderStatus.DELIVERED || order.getAdminStatus() == AdminOrderStatus.DELIVERED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ALREADY_DELIVERED", "Delivered orders cannot be cancelled");
        }
        if (order.getStatus() == OrderStatus.CANCELLED || order.getAdminStatus() == AdminOrderStatus.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_CANCELLED", "Order is already cancelled");
        }

        boolean wasPendingPayment = order.getStatus() == OrderStatus.PENDING_PAYMENT;
        order.setStatus(OrderStatus.CANCELLED);
        order.setAdminStatus(AdminOrderStatus.CANCELLED);
        order.setStudentStatus(StudentOrderStatus.CANCELLED);
        order.setCancelledAt(LocalDateTime.now(canteenClock));
        order.setCancellationReason(reason != null && !reason.isBlank() ? reason.trim() : "Cancelled by admin");

        LocalDate today = LocalDate.now(canteenClock);
        LocalTime now = LocalTime.now(canteenClock);
        TimeSlot slot = order.getTimeSlot();
        boolean slotNotExpired = slot.getSlotDate().isAfter(today)
                || (slot.getSlotDate().equals(today) && slot.getEndTime().isAfter(now));

        if (wasPendingPayment) {
            TimeSlot locked = timeSlotRepository.findByIdForUpdate(slot.getId()).orElse(null);
            if (locked != null) {
                locked.setReservedCount(Math.max(0, locked.getReservedCount() - 1));
                timeSlotRepository.save(locked);
            }
        } else if (order.isSlotCapacityCounted() && slotNotExpired) {
            slotService.releaseSlotCapacity(slot.getId());
            order.setSlotCapacityCounted(false);
        }

        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            order.setPaymentStatus(PaymentStatus.REFUND_PENDING);
        }

        return toAdminResponse(orderRepository.save(order));
    }

    @Transactional
    public int releaseExpiredPaymentReservations() {
        List<Order> expired = orderRepository.findExpiredReservations(
                OrderStatus.PENDING_PAYMENT, LocalDateTime.now(canteenClock));
        for (Order order : expired) {
            TimeSlot slot = timeSlotRepository.findByIdForUpdate(order.getTimeSlot().getId()).orElse(null);
            if (slot != null) {
                slot.setReservedCount(Math.max(0, slot.getReservedCount() - 1));
                timeSlotRepository.save(slot);
            }
            order.setStatus(OrderStatus.CANCELLED);
            order.setAdminStatus(AdminOrderStatus.CANCELLED);
            order.setStudentStatus(StudentOrderStatus.CANCELLED);
            order.setPaymentStatus(PaymentStatus.FAILED);
            order.setCancelledAt(LocalDateTime.now(canteenClock));
            order.setCancellationReason("Payment reservation expired");
            order.setReservationExpiresAt(null);
            orderRepository.save(order);
        }
        return expired.size();
    }

    @Transactional
    public int markExpiredOrdersAsNotDelivered() {
        LocalDate today = LocalDate.now(canteenClock);
        LocalTime now = LocalTime.now(canteenClock);
        List<Order> expired = orderRepository.findExpiredConfirmedOrders(today, now);
        for (Order order : expired) {
            order.setStatus(OrderStatus.NOT_DELIVERED);
            order.setAdminStatus(AdminOrderStatus.NOT_DELIVERED);
            order.setStudentStatus(StudentOrderStatus.NOT_DELIVERED);
            orderRepository.save(order);
        }
        return expired.size();
    }

    private PagedResponse<AdminOrderResponse> toPagedResponse(Page<Order> page) {
        return new PagedResponse<>(
                page.getContent().stream().map(this::toAdminResponse).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }

    public AdminOrderResponse toAdminResponse(Order order) {
        Transaction latestTx = transactionRepository.findFirstByOrderIdOrderByCreatedAtDesc(order.getId()).orElse(null);
        String razorpayPaymentId = latestTx != null ? latestTx.getRazorpayPaymentId() : null;
        String txRef = latestTx != null ? latestTx.getInternalTransactionId() : order.getTransactionReference();

        TimeSlot slot = order.getTimeSlot();
        String slotLabel = slot.getStartTime().format(SLOT_TIME_FMT) + " – " + slot.getEndTime().format(SLOT_TIME_FMT);

        List<AdminOrderItemResponse> itemResponses = order.getItems().stream()
                .map(i -> new AdminOrderItemResponse(
                        i.getId(),
                        i.getDish().getId(),
                        i.getDishName(),
                        i.getDish().getCategory().name(),
                        i.getQuantity(),
                        i.getUnitPrice(),
                        i.getUnitPrice(),
                        i.getSubtotal()
                ))
                .toList();

        return new AdminOrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getOrderNumber(),
                order.getStudent().getRegistrationNumber(),
                order.getStudent().getName(),
                order.getStudent().getPhone(),
                slot.getId(),
                slotLabel,
                order.getOrderDate(),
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
}
