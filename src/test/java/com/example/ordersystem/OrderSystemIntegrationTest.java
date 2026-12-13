package com.example.ordersystem;

import com.example.ordersystem.domain.OrderStatus;
import com.example.ordersystem.dto.AuthDtos.LoginRequest;
import com.example.ordersystem.dto.AuthDtos.RegisterRequest;
import com.example.ordersystem.dto.OrderDtos.CreateOrderRequest;
import com.example.ordersystem.dto.OrderDtos.OrderItemRequest;
import com.example.ordersystem.dto.OrderDtos.UpdateOrderStatusRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"app.admin.username=admin", "app.admin.password=admin-test-password"})
@AutoConfigureMockMvc
class OrderSystemIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registrationRequiresMatchingPasswords() throws Exception {
        String username = "confirmationtest";
        for (String confirmation : new String[]{null, "", "different123"}) {
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new RegisterRequest(username, "secret123", confirmation))))
                    .andExpect(status().isBadRequest());
        }
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest(username, "secret123", "secret123"))))
                .andExpect(status().isCreated());
    }

    @Test
    void fullAuthAndOrderLifecycleShouldWork() throws Exception {

        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isUnauthorized());

        RegisterRequest register = new RegisterRequest("testuser", "secret123", "secret123");
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("testuser"));

        LoginRequest login = new LoginRequest("testuser", "secret123");
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = loginJson.get("accessToken").asText();

        CreateOrderRequest createOrder = new CreateOrderRequest(List.of(
                new OrderItemRequest("Keyboard", 1, new BigDecimal("100.00")),
                new OrderItemRequest("Cable", 2, new BigDecimal("15.50"))
        ));

        MvcResult orderResult = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createOrder)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.totalAmount").value(131.00))
                .andReturn();

        long orderId = objectMapper.readTree(orderResult.getResponse().getContentAsString()).get("id").asLong();

        String userAuth = "Bearer " + token;
        mockMvc.perform(get("/api/orders").header("Authorization", userAuth))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/orders/" + orderId).header("Authorization", userAuth))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/orders/" + orderId).header("Authorization", userAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createOrder)))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/orders/" + orderId + "/status").header("Authorization", userAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateOrderStatusRequest(OrderStatus.PAID))))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/orders/" + orderId).header("Authorization", userAuth))
                .andExpect(status().isForbidden());

        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("admin", "admin-test-password"))))
                .andExpect(status().isOk())
                .andReturn();
        String adminAuth = "Bearer " + objectMapper.readTree(adminLogin.getResponse().getContentAsString())
                .get("accessToken").asText();

        mockMvc.perform(get("/api/orders").header("Authorization", adminAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("testuser"));
        mockMvc.perform(get("/api/orders/" + orderId).header("Authorization", adminAuth))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/orders/" + orderId).header("Authorization", adminAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateOrderRequest(List.of(
                                new OrderItemRequest("Mouse", 2, new BigDecimal("20.00"))
                        )))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmount").value(40.00));

        UpdateOrderStatusRequest statusUpdate = new UpdateOrderStatusRequest(OrderStatus.PAID);
        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .header("Authorization", adminAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusUpdate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
        mockMvc.perform(delete("/api/orders/" + orderId).header("Authorization", adminAuth))
                .andExpect(status().isNoContent());
    }
}
