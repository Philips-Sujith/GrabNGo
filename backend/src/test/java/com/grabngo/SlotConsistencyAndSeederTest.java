package com.grabngo;

import com.grabngo.config.DemoDataSeeder;
import com.grabngo.dto.AdminDtos.AdminOrderResponse;
import com.grabngo.dto.AdminDtos.DashboardAnalyticsResponse;
import com.grabngo.dto.AdminDtos.PagedResponse;
import com.grabngo.dto.AdminDtos.TimeSlotResponse;
import com.grabngo.dto.StudentDtos.TimeSlotDto;
import com.grabngo.entity.Order;
import com.grabngo.entity.OrderStatus;
import com.grabngo.entity.PaymentStatus;
import com.grabngo.entity.TimeSlot;
import com.grabngo.entity.Transaction;
import com.grabngo.repository.OrderRepository;
import com.grabngo.repository.TimeSlotRepository;
import com.grabngo.repository.TransactionRepository;
import com.grabngo.service.DashboardService;
import com.grabngo.service.OrderService;
import com.grabngo.service.SlotService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "app.canteen.seed-realistic-demo=true")
@Transactional
class SlotConsistencyAndSeederTest {

    @Autowired private DemoDataSeeder demoDataSeeder;
    @Autowired private SlotService slotService;
    @Autowired private OrderService orderService;
    @Autowired private DashboardService dashboardService;
    @Autowired private TimeSlotRepository timeSlotRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private TransactionRepository transactionRepository;
    @Autowired private Clock canteenClock;

    @Test
    void demoSeederIsIdempotentAndDoesNotDuplicateOrdersOrTransactions() {
        demoDataSeeder.seedIfEnabled();
        LocalDate today = LocalDate.now(canteenClock);
        long orderCountAfterFirstRun = orderRepository.findByOrderDate(today).size();
        long txnCountAfterFirstRun = transactionRepository.count();

        assertTrue(orderCountAfterFirstRun >= 200, "Expected realistic demo orders across populated slots");
        assertTrue(txnCountAfterFirstRun >= 200, "Expected matching transaction records for paid demo orders");

        List<TimeSlotResponse> slots = slotService.getAdminSlotsForDate(today);
        long fullCount = slots.stream().filter(s -> s.occupiedCount() == s.maxCapacity()).count();
        long emptyCount = slots.stream().filter(s -> s.occupiedCount() == 0).count();
        assertTrue(fullCount >= 2, "Expected full (50/50) slots, found " + fullCount);
        assertTrue(emptyCount >= 3, "Expected empty (0/50) slots, found " + emptyCount);
        assertTrue(slots.stream().allMatch(s -> s.occupiedCount() >= 0 && s.occupiedCount() <= s.maxCapacity()),
                "No slot may exceed maxCapacity");
        List<Integer> counts = slots.stream().map(TimeSlotResponse::occupiedCount).toList();
        assertTrue(counts.containsAll(List.of(8, 15, 23, 31)),
                "Expected varied occupancy levels across slots, got: " + counts);

        // Running seeder a second time must be a complete no-op
        demoDataSeeder.seedIfEnabled();

        assertEquals(orderCountAfterFirstRun, orderRepository.findByOrderDate(today).size(),
                "Second seeder invocation must not duplicate today's orders");
        assertEquals(txnCountAfterFirstRun, transactionRepository.count(),
                "Second seeder invocation must not duplicate transactions");
    }

    @Test
    void slotOccupancyMatchesReturnedSlotOrdersAndIgnoresStaleCounter() {
        demoDataSeeder.seedIfEnabled();
        LocalDate today = LocalDate.now(canteenClock);

        // Simulate the reported bug: artificially corrupt a slot's enrolledCount in DB
        List<TimeSlot> rawSlots = timeSlotRepository.findBySlotDateAndActiveTrueOrderByStartTimeAsc(today);
        assertFalse(rawSlots.isEmpty());
        TimeSlot emptyOrSmallSlot = rawSlots.get(rawSlots.size() - 1);
        long actualActiveCount = orderRepository.countActiveEnrolledBySlotId(emptyOrSmallSlot.getId());
        emptyOrSmallSlot.setEnrolledCount((int) actualActiveCount + 8);
        timeSlotRepository.saveAndFlush(emptyOrSmallSlot);

        // Admin slot query must reconcile from orders and match getOrdersBySlot exactly
        List<TimeSlotResponse> adminSlots = slotService.getAdminSlotsForDate(today);
        List<TimeSlotDto> studentSlots = slotService.getStudentSlots(today);
        assertEquals(adminSlots.size(), studentSlots.size());

        for (int i = 0; i < adminSlots.size(); i++) {
            TimeSlotResponse adminSlot = adminSlots.get(i);
            TimeSlotDto studentSlot = studentSlots.get(i);
            List<AdminOrderResponse> slotOrders = orderService.getOrdersBySlot(adminSlot.id());

            assertEquals(slotOrders.size(), adminSlot.occupiedCount(),
                    "Admin slot occupiedCount must match returned active orders for slot " + adminSlot.label());
            assertEquals(adminSlot.enrolledCount() + adminSlot.reservedCount(), adminSlot.occupiedCount());
            assertEquals(adminSlot.occupiedCount(), studentSlot.enrolledCount() + studentSlot.reservedCount(),
                    "Student slot occupancy must match admin slot occupancy for slot " + adminSlot.label());
            assertEquals(adminSlot.maxCapacity() - adminSlot.occupiedCount(), adminSlot.remainingCapacity());
        }
    }

    @Test
    void cancelledAndExpiredReservationsAreExcludedFromSlotOccupancyAndActiveOrders() {
        demoDataSeeder.seedIfEnabled();
        LocalDate today = LocalDate.now(canteenClock);
        List<TimeSlotResponse> slots = slotService.getAdminSlotsForDate(today);
        TimeSlotResponse target = slots.stream()
                .filter(s -> s.occupiedCount() > 0)
                .findFirst()
                .orElseThrow();

        int initialOccupied = target.occupiedCount();
        List<AdminOrderResponse> initialOrders = orderService.getOrdersBySlot(target.id());
        assertEquals(initialOccupied, initialOrders.size());

        // Cancel one non-cancelled order and verify occupancy & order list drop together
        AdminOrderResponse toCancel = initialOrders.stream()
                .filter(o -> o.adminStatus() != com.grabngo.entity.AdminOrderStatus.CANCELLED)
                .findFirst()
                .orElseThrow();
        orderService.cancelOrder(toCancel.id(), "Regression test cancellation");

        TimeSlotResponse updated = slotService.getAdminSlotsForDate(today).stream()
                .filter(s -> s.id().equals(target.id()))
                .findFirst()
                .orElseThrow();
        List<AdminOrderResponse> updatedOrders = orderService.getOrdersBySlot(target.id());

        assertEquals(initialOccupied - 1, updated.occupiedCount());
        assertEquals(updated.occupiedCount(), updatedOrders.size());
        assertTrue(updatedOrders.stream().noneMatch(o -> o.id().equals(toCancel.id())));
    }

    @Test
    void orderTabsAndDashboardAnalyticsAreConsistentWithOrders() {
        demoDataSeeder.seedIfEnabled();
        LocalDate today = LocalDate.now(canteenClock);

        PagedResponse<AdminOrderResponse> current = orderService.getCurrentSlotOrders(PageRequest.of(0, 100));
        PagedResponse<AdminOrderResponse> previous = orderService.getPreviousSlotOrders(PageRequest.of(0, 100));
        PagedResponse<AdminOrderResponse> upcoming = orderService.getUpcomingSlotOrders(PageRequest.of(0, 100));

        assertTrue(previous.content().stream().noneMatch(o -> o.adminStatus() == com.grabngo.entity.AdminOrderStatus.CANCELLED));
        assertTrue(current.content().stream().noneMatch(o -> o.adminStatus() == com.grabngo.entity.AdminOrderStatus.CANCELLED));
        assertTrue(upcoming.content().stream().noneMatch(o -> o.adminStatus() == com.grabngo.entity.AdminOrderStatus.CANCELLED));

        List<Order> dayOrders = orderRepository.findByOrderDate(today);
        long expectedNonPending = dayOrders.stream().filter(o -> o.getStatus() != OrderStatus.PENDING_PAYMENT).count();
        BigDecimal expectedRevenue = dayOrders.stream()
                .filter(o -> o.getPaymentStatus() == PaymentStatus.PAID
                        && o.getAdminStatus() != com.grabngo.entity.AdminOrderStatus.CANCELLED)
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        DashboardAnalyticsResponse analytics = dashboardService.getAnalyticsForDate(today);
        assertEquals(expectedNonPending, analytics.totalOrdersToday());
        assertEquals(0, expectedRevenue.compareTo(analytics.totalRevenueToday()));

        // All DEMO transactions must use DEMO_SEED payment method and no fake Razorpay signatures
        List<Transaction> demoTxns = transactionRepository.findAll().stream()
                .filter(t -> t.getInternalTransactionId() != null && t.getInternalTransactionId().startsWith(DemoDataSeeder.DEMO_TXN_PREFIX))
                .toList();
        assertFalse(demoTxns.isEmpty());
        for (Transaction t : demoTxns) {
            assertEquals(DemoDataSeeder.DEMO_PAYMENT_METHOD, t.getPaymentMethod());
            assertTrue(t.getRazorpayOrderId().startsWith("order_demo_"));
            assertTrue(t.getRazorpayPaymentId() == null || t.getRazorpayPaymentId().startsWith("pay_demo_"));
        }
    }
}
