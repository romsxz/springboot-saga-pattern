package com.saga.pattern.order.repository;

import com.saga.pattern.common.enums.OrderStatus;
import com.saga.pattern.order.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByCustomerId(String customerId);

    List<Order> findByStatus(OrderStatus status);

    Optional<Order> findBySagaId(String sagaId);

    List<Order> findByProductId(String productId);
}
