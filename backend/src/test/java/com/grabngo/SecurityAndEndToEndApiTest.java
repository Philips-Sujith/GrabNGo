package com.grabngo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityAndEndToEndApiTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void enforcesRoleBasedSecurityAcrossStudentAndAdminApis() throws Exception {
        // 1. Unauthenticated access to protected student/admin routes returns 401
        mockMvc.perform(get("/api/student/dashboard"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/dashboard/analytics"))
                .andExpect(status().isUnauthorized());

        // 2. Public endpoints work without token
        mockMvc.perform(get("/api/public/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(get("/api/public/menu"))
                .andExpect(status().isOk());

        // 3. Invalid JWT is rejected with 401
        mockMvc.perform(get("/api/student/dashboard")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());

        // 4. Register new student & log in
        String regPayload = """
                {
                  "registrationNumber": "2026SEC01",
                  "name": "Security Test Student",
                  "email": "sec2026@grabngo.edu",
                  "password": "Password123!",
                  "confirmPassword": "Password123!",
                  "phone": "9876501234"
                }
                """;
        String regRes = mockMvc.perform(post("/api/auth/student/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        String studentToken = objectMapper.readTree(regRes).get("token").asText();

        // 5. Student can access student endpoints, CANNOT access admin endpoints
        mockMvc.perform(get("/api/student/dashboard")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.student.registrationNumber").value("2026SEC01"));

        mockMvc.perform(get("/api/admin/dashboard/analytics")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // 6. Admin login works and enforces ADMIN role
        String adminLoginRes = mockMvc.perform(post("/api/auth/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"adminUniqueId\":\"ADM-001\",\"password\":\"Admin@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn().getResponse().getContentAsString();

        String adminToken = objectMapper.readTree(adminLoginRes).get("token").asText();

        mockMvc.perform(get("/api/admin/dashboard/analytics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/student/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());

        // 7. Admin adds a dish -> immediately appears in student menu
        String newDishPayload = """
                {
                  "dishName": "Integration Paneer Roll",
                  "description": "Freshly grilled paneer roll",
                  "price": 95.00,
                  "category": "VEG",
                  "initialQuantity": 15
                }
                """;
        mockMvc.perform(post("/api/admin/menu")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newDishPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dishName").value("Integration Paneer Roll"));

        String studentMenu = mockMvc.perform(get("/api/student/menu")
                        .param("search", "Integration Paneer Roll")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode menuArr = objectMapper.readTree(studentMenu);
        assert menuArr.isArray() && menuArr.size() == 1;
    }
}
