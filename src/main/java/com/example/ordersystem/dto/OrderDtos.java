package com.example.ordersystem.dto;

import com.example.ordersystem.domain.OrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {}

    public record OrderItemRequest(
            @NotBlank(message = "Название товара обязательно")
            String productName,

            @NotNull(message = "Количество обязательно")
            @Min(value = 1, message = "Количество должно быть больше 0")
            Integer quantity,

            @NotNull(message = "Цена обязательна")
            @DecimalMin(value = "0.0", inclusive = true, message = "Цена не может быть отрицательной")
            BigDecimal unitPrice
    ) {}

    public record CreateOrderRequest(
            @NotEmpty(message = "Заказ должен содержать хотя бы одну позицию")
            @Valid
            List<OrderItemRequest> items
    ) {}

    public record UpdateOrderStatusRequest(
            @NotNull(message = "Новый статус обязателен")
            OrderStatus status
    ) {}

    public record OrderItemResponse(
            Long id,
            String productName,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal
    ) {}

    public record OrderResponse(
            Long id,
            String username,
            OrderStatus status,
            BigDecimal totalAmount,
            Instant createdAt,
            Instant updatedAt,
            List<OrderItemResponse> items
    ) {}
}
