package com.example.ordersystem.service;

import com.example.ordersystem.domain.OrderEntity;
import com.example.ordersystem.domain.OrderItemEntity;
import com.example.ordersystem.domain.OrderStatus;
import com.example.ordersystem.domain.UserEntity;
import com.example.ordersystem.dto.OrderDtos.*;
import com.example.ordersystem.exception.ApiException;
import com.example.ordersystem.repository.OrderRepository;
import com.example.ordersystem.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    public OrderService(OrderRepository orderRepository, UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public OrderResponse createOrder(String username, CreateOrderRequest request) {
        UserEntity user = findUser(username);

        OrderEntity order = new OrderEntity();
        order.setUser(user);
        order.setStatus(OrderStatus.NEW);

        for (OrderItemRequest itemReq : request.items()) {
            OrderItemEntity item = new OrderItemEntity(
                    itemReq.productName().trim(),
                    itemReq.quantity(),
                    itemReq.unitPrice()
            );
            order.addItem(item);
        }
        order.recalculateTotal();

        OrderEntity saved = orderRepository.save(order);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getUserOrders(String username) {
        UserEntity user = findUser(username);
        return orderRepository.findAllByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(String username, Long orderId) {
        UserEntity user = findUser(username);
        OrderEntity order = orderRepository.findByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Заказ #" + orderId + " не найден"));
        return toResponse(order);
    }

    @Transactional
    public OrderResponse updateStatus(String username, Long orderId, OrderStatus newStatus) {
        UserEntity user = findUser(username);
        OrderEntity order = orderRepository.findByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Заказ #" + orderId + " не найден"));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Нельзя изменить статус отменённого заказа");
        }
        if (order.getStatus() == OrderStatus.DELIVERED && newStatus == OrderStatus.CANCELLED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Нельзя отменить уже доставленный заказ");
        }

        order.setStatus(newStatus);
        return toResponse(orderRepository.save(order));
    }

    @Transactional
    public void deleteOrder(String username, Long orderId) {
        UserEntity user = findUser(username);
        OrderEntity order = orderRepository.findByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Заказ #" + orderId + " не найден"));
        orderRepository.delete(order);
    }

    private UserEntity findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Пользователь не найден"));
    }

    private OrderResponse toResponse(OrderEntity order) {
        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getId(),
                        item.getProductName(),
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()))
                ))
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                itemResponses
        );
    }
}
