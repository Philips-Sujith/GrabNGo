package com.grabngo;

import com.grabngo.dto.AuthDtos.*;
import com.grabngo.dto.AdminDtos.*;
import com.grabngo.dto.PaymentDtos.VerifyPaymentRequest;
import com.grabngo.dto.StudentDtos.*;
import com.grabngo.entity.*;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.*;
import com.grabngo.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class StudentModuleIntegrationTest {

    @Autowired private StudentService studentService;
    @Autowired private MenuService menuService;
    @Autowired private OrderService orderService;
    @Autowired private PollService pollService;
    @Autowired private AuthService authService;
    @Autowired private AdminSuggestionService adminSuggestionService;
    @Autowired private RazorpayPaymentService paymentService;
    @Autowired private UserRepository userRepository;
    @Autowired private DishRepository dishRepository;
    @Autowired private TimeSlotRepository timeSlotRepository;
    @Autowired private PollRepository pollRepository;

    private User getDemoStudent() {
        return userRepository.findByRegistrationNumberIgnoreCase("2024CS0104").orElseThrow();
    }

    @Test
    void menuExcludesRemovedAndFiltersProperly() {
        menuService.addDishToDailyMenu(new CreateMenuItemRequest(
                "Hidden Dish", "Hidden", new BigDecimal("50.00"), DishCategory.VEG, 10, null));
        DishDto hidden = menuService.getStudentMenu(null, "Hidden Dish", null).get(0);
        menuService.removeFromDailyMenu(hidden.dailyMenuItemId());

        List<DishDto> all = menuService.getStudentMenu(null, null, null);
        assertTrue(all.stream().noneMatch(d -> "Hidden Dish".equals(d.name())));

        List<DishDto> vegOnly = menuService.getStudentMenu(DishCategory.VEG, null, "price_asc");
        assertTrue(vegOnly.stream().allMatch(d -> d.category() == DishCategory.VEG));
        for (int i = 1; i < vegOnly.size(); i++) {
            assertTrue(vegOnly.get(i - 1).price().compareTo(vegOnly.get(i).price()) <= 0);
        }
    }

    @Test
    void lowQuantityWithZeroRemainingIsOrderableButFinishedIsRejected() {
        User student = getDemoStudent();
        DishDto lowZero = menuService.getStudentMenu(null, null, null).stream()
                .filter(d -> d.availability() == DishAvailability.LOW_QUANTITY
                        && Integer.valueOf(0).equals(d.remainingQuantity()))
                .findFirst()
                .orElseThrow();

        DishDto finished = menuService.getStudentMenu(null, null, null).stream()
                .filter(d -> d.availability() == DishAvailability.FINISHED)
                .findFirst()
                .orElseThrow();

        TimeSlot openSlot = timeSlotRepository.findBySlotDateAndActiveTrueOrderByStartTimeAsc(LocalDate.now())
                .stream()
                .filter(s -> !s.isFull())
                .findFirst()
                .orElseThrow();

        OrderDto order = studentService.createOrder(student.getId(), new CreateOrderRequest(
                openSlot.getId(),
                List.of(new OrderItemRequest(lowZero.dishId(), lowZero.dailyMenuItemId(), 2))
        ));
        assertEquals(lowZero.price().multiply(BigDecimal.valueOf(2)), order.totalAmount());
        String expectedPrefix = LocalDate.now().format(DateTimeFormatter.ofPattern("ddMM"));
        assertTrue(order.orderNumber().startsWith(expectedPrefix));

        assertThrows(ApiException.class, () ->
                studentService.createOrder(student.getId(), new CreateOrderRequest(
                        openSlot.getId(),
                        List.of(new OrderItemRequest(finished.dishId(), finished.dailyMenuItemId(), 1))
                ))
        );
    }

    @Test
    void fullSlotIsRejectedAndSequentialOrderNumbersIncrement() {
        User student = getDemoStudent();
        DishDto available = menuService.getStudentMenu(null, null, null).stream()
                .filter(d -> d.availability() == DishAvailability.AVAILABLE)
                .findFirst()
                .orElseThrow();

        TimeSlot fullSlot = timeSlotRepository.save(TimeSlot.builder()
                .slotDate(LocalDate.now())
                .startTime(LocalTime.of(21, 30))
                .endTime(LocalTime.of(21, 45))
                .maxCapacity(50)
                .enrolledCount(50)
                .reservedCount(0)
                .active(true)
                .build());

        ApiException ex = assertThrows(ApiException.class, () ->
                studentService.createOrder(student.getId(), new CreateOrderRequest(
                        fullSlot.getId(),
                        List.of(new OrderItemRequest(available.dishId(), available.dailyMenuItemId(), 1))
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

        OrderDto o1 = studentService.createOrder(student.getId(), new CreateOrderRequest(
                openSlot.getId(), List.of(new OrderItemRequest(available.dishId(), available.dailyMenuItemId(), 1))));
        OrderDto o2 = studentService.createOrder(student.getId(), new CreateOrderRequest(
                openSlot.getId(), List.of(new OrderItemRequest(available.dishId(), available.dailyMenuItemId(), 1))));

        int n1 = Integer.parseInt(o1.orderNumber().substring(4));
        int n2 = Integer.parseInt(o2.orderNumber().substring(4));
        assertEquals(n1 + 1, n2);
    }

    @Test
    void razorpaySignatureVerificationAdminDeliveryAndOrderAgain() throws Exception {
        User student = getDemoStudent();
        DishDto available = menuService.getStudentMenu(null, null, null).stream()
                .filter(d -> d.availability() == DishAvailability.AVAILABLE)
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

        OrderDto order = studentService.createOrder(student.getId(), new CreateOrderRequest(
                slot.getId(), List.of(new OrderItemRequest(available.dishId(), available.dailyMenuItemId(), 1))));

        var rzpOrder = paymentService.createPaymentOrder(student.getId(), order.id());
        String paymentId = "pay_test_999";
        String sig = RazorpayPaymentService.hmacSha256Hex(
                rzpOrder.razorpayOrderId() + "|" + paymentId,
                "test_secret_12345"
        );

        assertThrows(ApiException.class, () ->
                paymentService.verifyPayment(student.getId(), new VerifyPaymentRequest(
                        order.id(), rzpOrder.razorpayOrderId(), paymentId, "bad_sig"))
        );

        var verified1 = paymentService.verifyPayment(student.getId(), new VerifyPaymentRequest(
                order.id(), rzpOrder.razorpayOrderId(), paymentId, sig));
        assertEquals(OrderStatus.CONFIRMED, verified1.orderStatus());
        assertEquals(PaymentStatus.PAID, verified1.paymentStatus());

        var verified2 = paymentService.verifyPayment(student.getId(), new VerifyPaymentRequest(
                order.id(), rzpOrder.razorpayOrderId(), paymentId, sig));
        assertEquals(OrderStatus.CONFIRMED, verified2.orderStatus());

        TimeSlot updatedSlot = timeSlotRepository.findById(slot.getId()).orElseThrow();
        assertEquals(11, updatedSlot.getEnrolledCount());
        assertEquals(0, updatedSlot.getReservedCount());

        // Admin marks delivered -> Student sees RECEIVED
        AdminOrderResponse delivered = orderService.markAsDelivered(order.id());
        assertEquals(AdminOrderStatus.DELIVERED, delivered.adminStatus());
        assertEquals(StudentOrderStatus.RECEIVED, delivered.studentStatus());

        OrderDto studentView = studentService.getOrder(student.getId(), order.id());
        assertEquals("Received", studentView.displayStatus());

        // Student Order Again prepares fresh cart
        OrderAgainResponse again = studentService.prepareOrderAgain(student.getId(), order.id());
        assertEquals(1, again.orderableItems().size());
    }

    @Test
    void votingSuggestionsAndAdminAuthWorkAcrossModules() {
        User student = getDemoStudent();
        AdminAuthResponse adminAuth = authService.adminLogin(new AdminLoginRequest("ADM-001", "Admin@123"));
        assertEquals("ADMIN", adminAuth.role());

        PollResponse createdPoll = pollService.createPoll(new CreatePollRequest(
                "Integration Poll",
                "Pick next dish",
                LocalDateTime.now().minusMinutes(5),
                LocalDateTime.now().plusHours(4),
                true,
                List.of(
                        new PollOptionInput("Samosa Chaat", "Tangy", null),
                        new PollOptionInput("Vada Pav", "Spicy", null)
                )
        ), "ADM-001");

        Long optId = createdPoll.options().get(0).id();
        PollDto voted = studentService.voteInPoll(student.getId(), createdPoll.id(), optId);
        assertTrue(voted.hasVoted());

        ApiException ex = assertThrows(ApiException.class, () ->
                studentService.voteInPoll(student.getId(), createdPoll.id(), optId)
        );
        assertEquals("ALREADY_VOTED", ex.getCode());

        // Suggestions student submit -> admin review
        SuggestionDto sug = studentService.createSuggestion(student.getId(),
                new SuggestionRequest(SuggestionCategory.FOOD_QUALITY, null, "More chutney please!"));
        SuggestionDto reviewed = adminSuggestionService.updateSuggestion(sug.id(),
                new UpdateSuggestionRequest(SuggestionStatus.REVIEWED, "Noted by counter team."));
        assertEquals(SuggestionStatus.REVIEWED, reviewed.status());
        assertEquals("Noted by counter team.", reviewed.adminRemarks());
    }
}
