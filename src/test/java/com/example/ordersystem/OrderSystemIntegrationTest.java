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

@SpringBootTest
@AutoConfigureMockMvc
class OrderSystemIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullAuthAndOrderLifecycleShouldWork() throws Exception {
        // 1. Запрос без токена должен вернуть 401
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isUnauthorized());

        // 2. Регистрация
        RegisterRequest register = new RegisterRequest("testuser", "secret123");
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("testuser"));

        // 3. Вход и получение JWT
        LoginRequest login = new LoginRequest("testuser", "secret123");
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = loginJson.get("accessToken").asText();

        // 4. Создание заказа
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

        // 5. Обновление статуса заказа
        UpdateOrderStatusRequest statusUpdate = new UpdateOrderStatusRequest(OrderStatus.PAID);
        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusUpdate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
    }
}
