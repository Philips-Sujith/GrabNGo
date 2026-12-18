package com.grabngo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grabngo.entity.*;
import com.grabngo.entity.enums.*;
import com.grabngo.repository.*;
import com.grabngo.service.OrderService;
import com.grabngo.service.SlotService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminModuleIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AdminRepository adminRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private DishRepository dishRepository;
    @Autowired private DailyMenuRepository dailyMenuRepository;
    @Autowired private DailyMenuItemRepository dailyMenuItemRepository;
    @Autowired private TimeSlotRepository timeSlotRepository;
    @Autowired private CanteenOrderRepository orderRepository;
    @Autowired private PaymentTransactionRepository transactionRepository;
    @Autowired private PollRepository pollRepository;
    @Autowired private VoteRepository voteRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private SlotService slotService;
    @Autowired private OrderService orderService;
    @Autowired private Clock canteenClock;

    private String adminToken;
    private String studentToken;
    private Student testStudent;

    @BeforeEach
    void setup() throws Exception {
        voteRepository.deleteAll();
        pollRepository.deleteAll();
        transactionRepository.deleteAll();
        orderRepository.deleteAll();
        dailyMenuItemRepository.deleteAll();
        dailyMenuRepository.deleteAll();
        dishRepository.deleteAll();
        timeSlotRepository.deleteAll();
        studentRepository.deleteAll();
        adminRepository.deleteAll();

        Admin admin = new Admin();
        admin.setAdminUniqueId("ADM-001");
        admin.setName("Test Admin");
        admin.setMobileNumber("9999999999");
        admin.setPasswordHash(passwordEncoder.encode("Admin@123"));
        admin.setActive(true);
        adminRepository.save(admin);

        testStudent = new Student();
        testStudent.setRegistrationNumber("22BCE1001");
        testStudent.setName("Aarav");
        testStudent.setEmail("aarav@uni.edu");
        testStudent.setPasswordHash(passwordEncoder.encode("Student@123"));
        testStudent.setActive(true);
        testStudent = studentRepository.save(testStudent);

        adminToken = loginAndExtractToken("/api/auth/admin/login",
                Map.of("adminUniqueId", "ADM-001", "password", "Admin@123"));
        studentToken = loginAndExtractToken("/api/auth/student/login",
                Map.of("registrationNumber", "22BCE1001", "password", "Student@123"));
    }

    private String loginAndExtractToken(String url, Map<String, String> payload) throws Exception {
        MvcResult res = mockMvc.perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void studentCannotAuthenticateViaAdminLoginOrAccessAdminApis() throws Exception {
        // Student credentials rejected on admin login
        mockMvc.perform(post("/api/auth/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("adminUniqueId", "22BCE1001", "password", "Student@123"))))
                .andExpect(status().isUnauthorized());

        // Student token forbidden on admin endpoints
        mockMvc.perform(get("/api/admin/dashboard/analytics")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // Unauthenticated rejected with 401
        mockMvc.perform(get("/api/admin/dashboard/analytics"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void menuZeroQuantityRemainsOrderableAsLowQuantityAndPriceChangesPreserveHistoricalAnalytics() throws Exception {
        // Admin adds a dish with quantity 2
        MvcResult addRes = mockMvc.perform(post("/api/admin/menu")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "dishName", "Paneer Roll",
                                "description", "Grilled paneer wrap",
                                "price", 80.00,
                                "category", "VEG",
                                "initialQuantity", 2,
                                "imageUrl", ""
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.availabilityStatus").value("LOW_QUANTITY"))
                .andReturn();

        Long menuItemId = objectMapper.readTree(addRes.getResponse().getContentAsString()).get("id").asLong();

        // Ensure future slot exists today or tomorrow
        LocalDate tomorrow = LocalDate.now(canteenClock).plusDays(1);
        List<TimeSlot> slots = slotService.ensureSlotsForDate(tomorrow);
        Long slotId = slots.get(0).getId();

        // Student places order of qty 2 -> remaining becomes 0, status must stay LOW_QUANTITY (still orderable!)
        mockMvc.perform(post("/api/student/orders")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "timeSlotId", slotId,
                                "items", List.of(Map.of("dailyMenuItemId", menuItemId, "quantity", 2)),
                                "razorpayPaymentId", "pay_test_1",
                                "razorpayOrderId", "ord_test_1"
                        ))))
                .andExpect(status().isCreated());

        DailyMenuItem updatedItem = dailyMenuItemRepository.findById(menuItemId).orElseThrow();
        assertThat(updatedItem.getRemainingQuantity()).isZero();
        assertThat(updatedItem.getAvailabilityStatus()).isEqualTo(MenuAvailabilityStatus.LOW_QUANTITY);
        assertThat(updatedItem.isOrderableByStudent()).isTrue();

        // Student can STILL order when remainingQuantity is 0!
        mockMvc.perform(post("/api/student/orders")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "timeSlotId", slotId,
                                "items", List.of(Map.of("dailyMenuItemId", menuItemId, "quantity", 1)),
                                "razorpayPaymentId", "pay_test_2",
                                "razorpayOrderId", "ord_test_2"
                        ))))
                .andExpect(status().isCreated());

        // Admin updates price from 80 to 100 -> historical order revenue must stay 3 * 80 = 240.00!
        mockMvc.perform(put("/api/admin/menu/" + menuItemId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "dishName", "Paneer Roll",
                                "description", "Grilled paneer wrap",
                                "price", 100.00,
                                "category", "VEG",
                                "remainingQuantity", 10,
                                "imageUrl", ""
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/dashboard/analytics")
                        .param("date", tomorrow.toString())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenueToday").value(240.00))
                .andExpect(jsonPath("$.highestSellingDish.dishName").value("Paneer Roll"))
                .andExpect(jsonPath("$.highestSellingDish.quantitySold").value(3));

        // Admin manually marks FINISHED -> student ordering must now fail
        mockMvc.perform(patch("/api/admin/menu/" + menuItemId + "/availability")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"FINISHED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderable").value(false));

        mockMvc.perform(post("/api/student/orders")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "timeSlotId", slotId,
                                "items", List.of(Map.of("dailyMenuItemId", menuItemId, "quantity", 1)),
                                "razorpayPaymentId", "pay_test_3",
                                "razorpayOrderId", "ord_test_3"
                        ))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void orderDeliveryCancellationAndExpiredAutoNotDeliveredFlow() throws Exception {
        // Add dish and create past & future slots
        MvcResult addRes = mockMvc.perform(post("/api/admin/menu")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "dishName", "Chicken Biryani",
                                "description", "Spiced rice",
                                "price", 150.00,
                                "category", "NON_VEG",
                                "initialQuantity", 20
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        Long menuItemId = objectMapper.readTree(addRes.getResponse().getContentAsString()).get("id").asLong();

        LocalDate tomorrow = LocalDate.now(canteenClock).plusDays(1);
        List<TimeSlot> futureSlots = slotService.ensureSlotsForDate(tomorrow);
        Long futureSlotId = futureSlots.get(0).getId();

        MvcResult ordRes = mockMvc.perform(post("/api/student/orders")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "timeSlotId", futureSlotId,
                                "items", List.of(Map.of("dailyMenuItemId", menuItemId, "quantity", 1)),
                                "razorpayPaymentId", "pay_deliv_1",
                                "razorpayOrderId", "ord_deliv_1"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode ord1Json = objectMapper.readTree(ordRes.getResponse().getContentAsString());
        Long orderId = ord1Json.get("id").asLong();
        String orderTokenId = ord1Json.get("orderTokenId").asText();
        assertThat(orderTokenId).matches("^\\d{8}$");

        // Accessible by both internal database ID and 8-digit customer-facing orderTokenId
        mockMvc.perform(get("/api/admin/orders/" + orderId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderTokenId").value(orderTokenId));
        mockMvc.perform(get("/api/admin/orders/" + orderTokenId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId));

        // Mark delivered -> adminStatus=DELIVERED, studentStatus=RECEIVED
        mockMvc.perform(patch("/api/admin/orders/" + orderId + "/deliver")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adminStatus").value("DELIVERED"))
                .andExpect(jsonPath("$.studentStatus").value("RECEIVED"));

        // Double delivery blocked
        mockMvc.perform(patch("/api/admin/orders/" + orderId + "/deliver")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Create second order and cancel it -> releases slot capacity & preserves payment as REFUND_PENDING
        MvcResult ord2Res = mockMvc.perform(post("/api/student/orders")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "timeSlotId", futureSlotId,
                                "items", List.of(Map.of("dailyMenuItemId", menuItemId, "quantity", 1)),
                                "razorpayPaymentId", "pay_cancel_2",
                                "razorpayOrderId", "ord_cancel_2"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        Long order2Id = objectMapper.readTree(ord2Res.getResponse().getContentAsString()).get("id").asLong();

        assertThat(timeSlotRepository.findById(futureSlotId).orElseThrow().getEnrolledCount()).isEqualTo(2);

        mockMvc.perform(patch("/api/admin/orders/" + order2Id + "/cancel")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Counter request\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adminStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.studentStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.paymentStatus").value("REFUND_PENDING"));

        assertThat(timeSlotRepository.findById(futureSlotId).orElseThrow().getEnrolledCount()).isEqualTo(1);

        // Expired slot order -> automatically marked NOT_DELIVERED by backend job
        TimeSlot pastSlot = new TimeSlot();
        pastSlot.setSlotDate(LocalDate.now(canteenClock).minusDays(1));
        pastSlot.setStartTime(LocalTime.of(9, 0));
        pastSlot.setEndTime(LocalTime.of(9, 15));
        pastSlot.setMaxCapacity(50);
        pastSlot.setEnrolledCount(1);
        pastSlot = timeSlotRepository.save(pastSlot);

        CanteenOrder expiredOrder = new CanteenOrder();
        expiredOrder.setOrderTokenId("17120001");
        expiredOrder.setStudent(testStudent);
        expiredOrder.setTimeSlot(pastSlot);
        expiredOrder.setOrderDate(pastSlot.getSlotDate());
        expiredOrder.setTotalAmount(new BigDecimal("150.00"));
        expiredOrder.setPaymentStatus(PaymentStatus.PAID);
        expiredOrder.setAdminStatus(AdminOrderStatus.CONFIRMED);
        expiredOrder.setStudentStatus(StudentOrderStatus.PLACED);
        expiredOrder = orderRepository.save(expiredOrder);

        int marked = orderService.markExpiredOrdersAsNotDelivered();
        assertThat(marked).isEqualTo(1);

        CanteenOrder reloaded = orderRepository.findById(expiredOrder.getId()).orElseThrow();
        assertThat(reloaded.getAdminStatus()).isEqualTo(AdminOrderStatus.NOT_DELIVERED);
        assertThat(reloaded.getStudentStatus()).isEqualTo(StudentOrderStatus.NOT_DELIVERED);
    }

    @Test
    void pollWinnerDoesNotAutoAddToMenuAndProfileAdminIdIsImmutable() throws Exception {
        LocalDateTime now = LocalDateTime.now(canteenClock);
        MvcResult pollRes = mockMvc.perform(post("/api/admin/polls")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "New Snack",
                                "description", "Pick a snack",
                                "startTime", now.minusHours(1).toString(),
                                "endTime", now.plusHours(5).toString(),
                                "publishImmediately", true,
                                "options", List.of(
                                        Map.of("dishName", "Aloo Tikki", "description", "Crispy patty"),
                                        Map.of("dishName", "Momos", "description", "Steamed dumplings")
                                )
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode pollJson = objectMapper.readTree(pollRes.getResponse().getContentAsString());
        Long pollId = pollJson.get("id").asLong();
        Long optionId = pollJson.get("options").get(0).get("id").asLong();

        // Student votes once; second vote fails with 409
        mockMvc.perform(post("/api/student/polls/" + pollId + "/vote")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"optionId\":" + optionId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVotes").value(1));

        mockMvc.perform(post("/api/student/polls/" + pollId + "/vote")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"optionId\":" + optionId + "}"))
                .andExpect(status().isConflict());

        // Select winner -> does NOT add to menu automatically
        long dishesBefore = dishRepository.count();
        mockMvc.perform(patch("/api/admin/polls/" + pollId + "/winner")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"winningOptionId\":" + optionId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.winningOptionId").value(optionId));
        assertThat(dishRepository.count()).isEqualTo(dishesBefore);

        // Explicit introduce-to-menu adds the dish
        mockMvc.perform(post("/api/admin/polls/" + pollId + "/introduce-to-menu")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "winningOptionId", optionId,
                                "price", 45.00,
                                "category", "VEG",
                                "initialQuantity", 30
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dishName").value("Aloo Tikki"));
        assertThat(dishRepository.count()).isEqualTo(dishesBefore + 1);

        // Profile update & password change
        mockMvc.perform(put("/api/admin/profile")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Updated Admin\",\"mobileNumber\":\"+91 9000011111\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adminUniqueId").value("ADM-001"))
                .andExpect(jsonPath("$.name").value("Updated Admin"));

        mockMvc.perform(put("/api/admin/profile/password")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Admin@123\",\"newPassword\":\"NewAdmin@456\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"adminUniqueId\":\"ADM-001\",\"password\":\"NewAdmin@456\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void slotCapacityEnforcedAtomicallyTransactionsFilteredAndDailyMenuResetPreservesDishes() throws Exception {
        // Add dish and configure slot max capacity = 1 for capacity enforcement check
        MvcResult addRes = mockMvc.perform(post("/api/admin/menu")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "dishName", "Masala Dosa",
                                "description", "Crispy dosa",
                                "price", 60.00,
                                "category", "VEG",
                                "initialQuantity", 25
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        Long menuItemId = objectMapper.readTree(addRes.getResponse().getContentAsString()).get("id").asLong();

        LocalDate tomorrow = LocalDate.now(canteenClock).plusDays(1);
        TimeSlot tightSlot = new TimeSlot();
        tightSlot.setSlotDate(tomorrow);
        tightSlot.setStartTime(LocalTime.of(10, 0));
        tightSlot.setEndTime(LocalTime.of(10, 15));
        tightSlot.setMaxCapacity(1);
        tightSlot.setEnrolledCount(0);
        tightSlot = timeSlotRepository.save(tightSlot);

        // First order succeeds
        mockMvc.perform(post("/api/student/orders")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "timeSlotId", tightSlot.getId(),
                                "items", List.of(Map.of("dailyMenuItemId", menuItemId, "quantity", 2)),
                                "razorpayPaymentId", "pay_tx_100",
                                "razorpayOrderId", "ord_tx_100"
                        ))))
                .andExpect(status().isCreated());

        // Second order on full slot returns 409 Conflict
        mockMvc.perform(post("/api/student/orders")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "timeSlotId", tightSlot.getId(),
                                "items", List.of(Map.of("dailyMenuItemId", menuItemId, "quantity", 1)),
                                "razorpayPaymentId", "pay_tx_101",
                                "razorpayOrderId", "ord_tx_101"
                        ))))
                .andExpect(status().isConflict());

        // Transaction history query verifies persisted transaction & totalSuccessfulAmount
        mockMvc.perform(get("/api/admin/transactions")
                        .param("search", "pay_tx_100")
                        .param("status", "SUCCESS")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalSuccessfulAmount").value(120.00));

        // Upcoming orders tab shows the order
        mockMvc.perform(get("/api/admin/orders/upcoming")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        // Daily menu reset restores default quantity while keeping orders & transactions intact
        mockMvc.perform(post("/api/admin/menu/reset")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].remainingQuantity").value(25))
                .andExpect(jsonPath("$[0].availabilityStatus").value("AVAILABLE"));

        assertThat(orderRepository.count()).isEqualTo(1);
        assertThat(transactionRepository.count()).isEqualTo(1);
    }
}
