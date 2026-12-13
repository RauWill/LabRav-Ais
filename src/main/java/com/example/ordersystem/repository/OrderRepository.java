package com.example.ordersystem.repository;

import com.example.ordersystem.domain.OrderEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {

    @EntityGraph(attributePaths = {"items", "user"})
    List<OrderEntity> findAllByOrderByCreatedAtDesc();
}
