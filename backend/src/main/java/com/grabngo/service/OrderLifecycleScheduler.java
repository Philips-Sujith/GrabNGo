package com.grabngo.service;

import com.grabngo.entity.*;
import com.grabngo.repository.OrderRepository;
import com.grabngo.repository.TimeSlotRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class OrderLifecycleScheduler {

    private static final Logger log = LoggerFactory.getLogger(OrderLifecycleScheduler.class);

    private final OrderRepository orderRepository;
    private final TimeSlotRepository timeSlotRepository;

    public OrderLifecycleScheduler(OrderRepository orderRepository, TimeSlotRepository timeSlotRepository) {
        this.orderRepository = orderRepository;
        this.timeSlotRepository = timeSlotRepository;
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void processOrderLifecycle() {
        releaseExpiredPaymentReservations();
        markExpiredConfirmedOrdersNotDelivered();
    }

    public void releaseExpiredPaymentReservations() {
        List<Order> expired = orderRepository.findExpiredReservations(
                OrderStatus.PENDING_PAYMENT, LocalDateTime.now());
        for (Order order : expired) {
            TimeSlot slot = timeSlotRepository.findByIdForUpdate(order.getTimeSlot().getId()).orElse(null);
            if (slot != null) {
                slot.setReservedCount(Math.max(0, slot.getReservedCount() - 1));
                timeSlotRepository.save(slot);
            }
            order.setStatus(OrderStatus.CANCELLED);
            order.setPaymentStatus(PaymentStatus.FAILED);
            order.setReservationExpiresAt(null);
            orderRepository.save(order);
            log.info("Released expired payment reservation for order {}", order.getOrderNumber());
        }
    }

    public void markExpiredConfirmedOrdersNotDelivered() {
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();
        List<Order> uncollected = orderRepository.findExpiredConfirmedOrders(today, now);
        for (Order order : uncollected) {
            order.setStatus(OrderStatus.NOT_DELIVERED);
            orderRepository.save(order);
            log.info("Marked uncollected order {} as NOT_DELIVERED", order.getOrderNumber());
        }
    }
}
