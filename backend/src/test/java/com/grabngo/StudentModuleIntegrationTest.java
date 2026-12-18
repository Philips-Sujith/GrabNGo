package com.grabngo;

import com.grabngo.dto.PaymentDtos.VerifyPaymentRequest;
import com.grabngo.dto.StudentDtos.*;
import com.grabngo.entity.*;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.*;
import com.grabngo.service.RazorpayPaymentService;
import com.grabngo.service.StudentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class StudentModuleIntegrationTest {

    @Autowired
    private StudentService studentService;

    @Autowired
    private RazorpayPaymentService paymentService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DishRepository dishRepository;

    @Autowired
    private TimeSlotRepository timeSlotRepository;

    @Autowired
    private PollRepository pollRepository;

    private User getDemoStudent() {
        return userRepository.findByEmail("student@grabngo.edu").orElseThrow();
    }

    @Test
    void menuExcludesRemovedAndFiltersProperly() {
        dishRepository.save(Dish.builder()
                .name("Hidden Dish")
                .price(new BigDecimal("50.00"))
                .category(DishCategory.VEG)
                .availability(DishAvailability.REMOVED)
                .build());

        List<DishDto> all = studentService.getMenu(null, null, null);
        assertTrue(all.stream().noneMatch(d -> "Hidden Dish".equals(d.name())));

        List<DishDto> vegOnly = studentService.getMenu(DishCategory.VEG, null, "price_asc");
        assertTrue(vegOnly.stream().allMatch(d -> d.category() == DishCategory.VEG));
        for (int i = 1; i < vegOnly.size(); i++) {
            assertTrue(vegOnly.get(i - 1).price().compareTo(vegOnly.get(i).price()) <= 0);
        }
    }

    @Test
    void lowQuantityWithZeroRemainingIsOrderableButFinishedIsRejected() {
        User student = getDemoStudent();
        Dish lowZero = dishRepository.findAll().stream()
                .filter(d -> d.getAvailability() == DishAvailability.LOW_QUANTITY
                        && Integer.valueOf(0).equals(d.getRemainingQuantity()))
                .findFirst()
                .orElseThrow();

        Dish finished = dishRepository.findAll().stream()
                .filter(d -> d.getAvailability() == DishAvailability.FINISHED)
                .findFirst()
                .orElseThrow();

        TimeSlot openSlot = timeSlotRepository.findBySlotDateAndActiveTrueOrderByStartTimeAsc(LocalDate.now())
                .stream()
                .filter(s -> !s.isFull())
                .findFirst()
                .orElseThrow();

        // Low quantity with 0 remaining MUST succeed
        OrderDto order = studentService.createOrder(student, new CreateOrderRequest(
                openSlot.getId(),
                List.of(new OrderItemRequest(lowZero.getId(), 2))
        ));
        assertEquals(lowZero.getPrice().multiply(BigDecimal.valueOf(2)), order.totalAmount());
        String expectedPrefix = LocalDate.now().format(DateTimeFormatter.ofPattern("ddMM"));
        assertTrue(order.orderNumber().startsWith(expectedPrefix));

        // Finished item MUST be rejected
        assertThrows(ApiException.class, () ->
                studentService.createOrder(student, new CreateOrderRequest(
                        openSlot.getId(),
                        List.of(new OrderItemRequest(finished.getId(), 1))
                ))
        );
    }

    @Test
    void fullSlotIsRejectedAndSequentialOrderNumbersIncrement() {
        User student = getDemoStudent();
        Dish available = dishRepository.findAll().stream()
                .filter(d -> d.getAvailability() == DishAvailability.AVAILABLE)
                .findFirst()
                .orElseThrow();

        TimeSlot fullSlot = timeSlotRepository.findBySlotDateAndActiveTrueOrderByStartTimeAsc(LocalDate.now())
                .stream()
                .filter(TimeSlot::isFull)
                .findFirst()
                .orElseThrow();

        ApiException ex = assertThrows(ApiException.class, () ->
                studentService.createOrder(student, new CreateOrderRequest(
                        fullSlot.getId(),
                        List.of(new OrderItemRequest(available.getId(), 1))
                ))
        );
        assertEquals("SLOT_FULL", ex.getCode());

        TimeSlot openSlot = timeSlotRepository.save(TimeSlot.builder()
                .slotDate(LocalDate.now())
                .startTime(LocalTime.of(22, 0))
                .endTime(LocalTime.of(22, 15))
                .maxCapacity(50)
                .enrolledCount(0)
                .reservedCount(0)
                .active(true)
                .build());

        OrderDto o1 = studentService.createOrder(student, new CreateOrderRequest(
                openSlot.getId(), List.of(new OrderItemRequest(available.getId(), 1))));
        OrderDto o2 = studentService.createOrder(student, new CreateOrderRequest(
                openSlot.getId(), List.of(new OrderItemRequest(available.getId(), 1))));

        int n1 = Integer.parseInt(o1.orderNumber().substring(4));
        int n2 = Integer.parseInt(o2.orderNumber().substring(4));
        assertEquals(n1 + 1, n2);
    }

    @Test
    void razorpaySignatureVerificationAndIdempotency() throws Exception {
        User student = getDemoStudent();
        Dish available = dishRepository.findAll().stream()
                .filter(d -> d.getAvailability() == DishAvailability.AVAILABLE)
                .findFirst()
                .orElseThrow();

        TimeSlot slot = timeSlotRepository.save(TimeSlot.builder()
                .slotDate(LocalDate.now())
                .startTime(LocalTime.of(23, 0))
                .endTime(LocalTime.of(23, 15))
                .maxCapacity(50)
                .enrolledCount(10)
                .reservedCount(0)
                .active(true)
                .build());

        OrderDto order = studentService.createOrder(student, new CreateOrderRequest(
                slot.getId(), List.of(new OrderItemRequest(available.getId(), 1))));

        var rzpOrder = paymentService.createPaymentOrder(student, order.id());
        String paymentId = "pay_test_999";
        String sig = RazorpayPaymentService.hmacSha256Hex(
                rzpOrder.razorpayOrderId() + "|" + paymentId,
                "test_secret_12345"
        );

        // Invalid signature fails
        assertThrows(ApiException.class, () ->
                paymentService.verifyPayment(student, new VerifyPaymentRequest(
                        order.id(), rzpOrder.razorpayOrderId(), paymentId, "bad_sig"))
        );

        // Valid signature confirms order & increments enrolledCount once
        var verified1 = paymentService.verifyPayment(student, new VerifyPaymentRequest(
                order.id(), rzpOrder.razorpayOrderId(), paymentId, sig));
        assertEquals(OrderStatus.CONFIRMED, verified1.orderStatus());
        assertEquals(PaymentStatus.PAID, verified1.paymentStatus());

        // Duplicate callback is idempotent
        var verified2 = paymentService.verifyPayment(student, new VerifyPaymentRequest(
                order.id(), rzpOrder.razorpayOrderId(), paymentId, sig));
        assertEquals(OrderStatus.CONFIRMED, verified2.orderStatus());

        TimeSlot updatedSlot = timeSlotRepository.findById(slot.getId()).orElseThrow();
        assertEquals(11, updatedSlot.getEnrolledCount());
        assertEquals(0, updatedSlot.getReservedCount());
    }

    @Test
    void votingEnforcesOneVotePerStudentPerPoll() {
        User student = getDemoStudent();
        Poll poll = pollRepository.findByActiveTrueOrderByIdDesc().get(0);
        Long optId = poll.getOptions().get(0).getId();

        PollDto voted = studentService.voteInPoll(student, poll.getId(), optId);
        assertTrue(voted.hasVoted());

        ApiException ex = assertThrows(ApiException.class, () ->
                studentService.voteInPoll(student, poll.getId(), optId)
        );
        assertEquals("ALREADY_VOTED", ex.getCode());
    }
}
