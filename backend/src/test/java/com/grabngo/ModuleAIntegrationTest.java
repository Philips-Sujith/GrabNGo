package com.grabngo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grabngo.entity.*;
import com.grabngo.repository.MenuItemRepository;
import com.grabngo.repository.OrderRepository;
import com.grabngo.repository.SuggestionRepository;
import com.grabngo.repository.UserRepository;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ModuleAIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MenuItemRepository menuItemRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private SuggestionRepository suggestionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        suggestionRepository.deleteAll();
        orderRepository.deleteAll();
        userRepository.deleteAll();
        menuItemRepository.deleteAll();
    }

    @Test
    void studentRegistrationDuplicateLoginAndProfileUpdateFlow() throws Exception {
        String registerPayload = """
                {
                  "registrationNumber": "22CS1001",
                  "fullName": "Aarav Sharma",
                  "mobileNumber": "9876543210",
                  "password": "password123",
                  "confirmPassword": "password123"
                }
                """;

        // 1. Register student
        mockMvc.perform(post("/api/auth/student/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.registrationNumber").value("22CS1001"));

        User stored = userRepository.findByRegistrationNumberIgnoreCase("22CS1001").orElseThrow();
        assertThat(stored.getPasswordHash()).isNotEqualTo("password123");
        assertThat(passwordEncoder.matches("password123", stored.getPasswordHash())).isTrue();

        // 2. Duplicate registration rejected
        mockMvc.perform(post("/api/auth/student/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isConflict());

        // 3. Invalid login rejected
        mockMvc.perform(post("/api/auth/student/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"registrationNumber": "22CS1001", "password": "wrong"}
                                """))
                .andExpect(status().isUnauthorized());

        // 4. Valid login returns JWT
        MvcResult loginResult = mockMvc.perform(post("/api/auth/student/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"registrationNumber": "22CS1001", "password": "password123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String token = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("token").asText();

        // 5. Update profile & password
        mockMvc.perform(put("/api/student/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Aarav K Sharma",
                                  "mobileNumber": "9123456789",
                                  "currentPassword": "password123",
                                  "newPassword": "newpassword123",
                                  "confirmNewPassword": "newpassword123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Aarav K Sharma"))
                .andExpect(jsonPath("$.registrationNumber").value("22CS1001"));
    }

    @Test
    void orderHistoryIsolationAndOrderAgainUsesCurrentPricesAndAvailability() throws Exception {
        String tokenA = registerAndLogin("22CS2001", "Student One");
        String tokenB = registerAndLogin("22CS2002", "Student Two");

        User studentA = userRepository.findByRegistrationNumberIgnoreCase("22CS2001").orElseThrow();

        MenuItem dosa = new MenuItem();
        dosa.setName("Masala Dosa");
        dosa.setCategory("South Indian");
        dosa.setPrice(new BigDecimal("65.00")); // Current price is 65 (was 50)
        dosa.setAvailable(true);
        dosa = menuItemRepository.save(dosa);

        MenuItem samosa = new MenuItem();
        samosa.setName("Samosa");
        samosa.setCategory("Snacks");
        samosa.setPrice(new BigDecimal("30.00"));
        samosa.setAvailable(false); // No longer available
        samosa = menuItemRepository.save(samosa);

        Order order = new Order();
        order.setOrderNumber("ORD-9001");
        order.setStudent(studentA);
        order.setSlotLabel("12:30 PM - 01:00 PM");
        order.setTotalAmount(new BigDecimal("130.00"));
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setDeliveryStatus(OrderDeliveryStatus.RECEIVED);
        order.setTransactionReference("pay_test_123");

        OrderItem item1 = new OrderItem();
        item1.setOrder(order);
        item1.setMenuItem(dosa);
        item1.setDishNameSnapshot("Masala Dosa");
        item1.setUnitPriceSnapshot(new BigDecimal("50.00"));
        item1.setQuantity(2);
        item1.setLineTotal(new BigDecimal("100.00"));

        OrderItem item2 = new OrderItem();
        item2.setOrder(order);
        item2.setMenuItem(samosa);
        item2.setDishNameSnapshot("Samosa");
        item2.setUnitPriceSnapshot(new BigDecimal("30.00"));
        item2.setQuantity(1);
        item2.setLineTotal(new BigDecimal("30.00"));

        order.setItems(List.of(item1, item2));
        order = orderRepository.save(order);

        // Student B cannot see Student A's orders or Order Again
        mockMvc.perform(get("/api/student/orders/history")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(post("/api/student/orders/" + order.getId() + "/order-again")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Student A's Order Again recalculates at current price (65 * 2 = 130) and flags Samosa unavailable
        mockMvc.perform(post("/api/student/orders/" + order.getId() + "/order-again")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderableItems.length()").value(1))
                .andExpect(jsonPath("$.orderableItems[0].currentPrice").value(65.00))
                .andExpect(jsonPath("$.unavailableItems.length()").value(1))
                .andExpect(jsonPath("$.unavailableItems[0].dishName").value("Samosa"))
                .andExpect(jsonPath("$.recalculatedTotal").value(130.00));

        // Student A can submit a suggestion
        mockMvc.perform(post("/api/student/suggestions")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "category": "FOOD_QUALITY",
                                  "relatedDishId": %d,
                                  "description": "Dosa was crispy and fresh!"
                                }
                                """.formatted(dosa.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"));
    }

    private String registerAndLogin(String regNo, String name) throws Exception {
        mockMvc.perform(post("/api/auth/student/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "registrationNumber": "%s",
                                  "fullName": "%s",
                                  "mobileNumber": "9876543210",
                                  "password": "password123",
                                  "confirmPassword": "password123"
                                }
                                """.formatted(regNo, name)))
                .andExpect(status().isCreated());

        MvcResult res = mockMvc.perform(post("/api/auth/student/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"registrationNumber": "%s", "password": "password123"}
                                """.formatted(regNo)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode node = objectMapper.readTree(res.getResponse().getContentAsString());
        return node.get("token").asText();
    }
}
