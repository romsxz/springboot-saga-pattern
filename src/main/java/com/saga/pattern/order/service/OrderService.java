package com.saga.pattern.order.service;

import com.saga.pattern.common.enums.OrderStatus;
import com.saga.pattern.common.exception.ResourceNotFoundException;
import com.saga.pattern.inventory.model.Inventory;
import com.saga.pattern.inventory.repository.InventoryRepository;
import com.saga.pattern.order.dto.CreateOrderRequest;
import com.saga.pattern.order.model.Order;
import com.saga.pattern.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Manages the lifecycle of Order entities.
 *
 * <p>This service is responsible for CRUD operations on orders. It does NOT
 * directly interact with the saga — that responsibility belongs to the
 * {@code OrderSagaOrchestrator}. The clean separation ensures each class
 * has a single responsibility.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final InventoryRepository inventoryRepository;

    /**
     * Creates an Order in PENDING state before the saga begins execution.
     * Prices are resolved from the inventory catalog to ensure consistency.
     */
    @Transactional
    public Order createPendingOrder(CreateOrderRequest request) {
        Inventory inventory = inventoryRepository.findByProductId(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product", request.getProductId()));

        Order order = Order.builder()
                .customerId(request.getCustomerId())
                .productId(request.getProductId())
                .productName(inventory.getProductName())
                .quantity(request.getQuantity())
                .unitPrice(inventory.getUnitPrice())
                .totalAmount(inventory.getUnitPrice().multiply(java.math.BigDecimal.valueOf(request.getQuantity())))
                .deliveryAddress(request.getDeliveryAddress())
                .status(OrderStatus.PENDING)
                .failureScenario(request.getFailureScenario())
                .build();

        Order saved = orderRepository.save(order);
        log.info("Order created with ID: {} for customer: {}", saved.getId(), saved.getCustomerId());
        return saved;
    }

    @Transactional
    public Order updateStatus(Long orderId, OrderStatus status) {
        Order order = findById(orderId);
        order.setStatus(status);
        return orderRepository.save(order);
    }

    @Transactional
    public Order save(Order order) {
        return orderRepository.save(order);
    }

    @Transactional(readOnly = true)
    public Order findById(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
    }

    @Transactional(readOnly = true)
    public List<Order> findAll() {
        return orderRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Order> findByCustomer(String customerId) {
        return orderRepository.findByCustomerId(customerId);
    }

    @Transactional(readOnly = true)
    public List<Order> findByStatus(OrderStatus status) {
        return orderRepository.findByStatus(status);
    }

    /**
     * Cancels an order. Only PENDING or FAILED orders can be cancelled.
     */
    @Transactional
    public Order cancelOrder(Long orderId) {
        Order order = findById(orderId);
        if (order.getStatus() == OrderStatus.COMPLETED) {
            throw new IllegalArgumentException("Cannot cancel a completed order. Please initiate a return.");
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalArgumentException("Order is already cancelled.");
        }
        order.setStatus(OrderStatus.CANCELLED);
        return orderRepository.save(order);
    }
}
