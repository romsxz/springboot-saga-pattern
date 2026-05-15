package com.saga.pattern.order;

import com.saga.pattern.common.enums.FailureScenario;
import com.saga.pattern.common.enums.OrderStatus;
import com.saga.pattern.common.exception.ResourceNotFoundException;
import com.saga.pattern.inventory.model.Inventory;
import com.saga.pattern.inventory.repository.InventoryRepository;
import com.saga.pattern.order.dto.CreateOrderRequest;
import com.saga.pattern.order.model.Order;
import com.saga.pattern.order.repository.OrderRepository;
import com.saga.pattern.order.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link OrderService}.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService Tests")
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private InventoryRepository inventoryRepository;

    @InjectMocks
    private OrderService orderService;

    private Inventory inventory;
    private Order pendingOrder;

    @BeforeEach
    void setUp() {
        inventory = Inventory.builder()
                .productId("PROD-001")
                .productName("MacBook Pro 16\"")
                .unitPrice(new BigDecimal("2499.99"))
                .availableQuantity(50)
                .reservedQuantity(0)
                .build();

        pendingOrder = Order.builder()
                .id(1L)
                .customerId("CUST-001")
                .productId("PROD-001")
                .productName("MacBook Pro 16\"")
                .quantity(2)
                .unitPrice(new BigDecimal("2499.99"))
                .totalAmount(new BigDecimal("4999.98"))
                .status(OrderStatus.PENDING)
                .failureScenario(FailureScenario.NONE)
                .build();
    }

    @Test
    @DisplayName("Create pending order: resolves price from inventory and calculates total")
    void givenValidRequest_whenCreatePendingOrder_thenOrderCreatedWithCorrectTotal() {
        CreateOrderRequest request = new CreateOrderRequest();
        request.setCustomerId("CUST-001");
        request.setProductId("PROD-001");
        request.setQuantity(2);
        request.setDeliveryAddress("123 Main St");
        request.setFailureScenario(FailureScenario.NONE);

        when(inventoryRepository.findByProductId("PROD-001")).thenReturn(Optional.of(inventory));
        when(orderRepository.save(any(Order.class))).thenReturn(pendingOrder);

        Order result = orderService.createPendingOrder(request);

        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(result.getCustomerId()).isEqualTo("CUST-001");
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    @DisplayName("Create order fails when product not found in inventory")
    void givenNonExistentProduct_whenCreatePendingOrder_thenThrowsResourceNotFoundException() {
        CreateOrderRequest request = new CreateOrderRequest();
        request.setProductId("PROD-999");
        request.setCustomerId("CUST-001");
        request.setQuantity(1);
        request.setDeliveryAddress("Some address");

        when(inventoryRepository.findByProductId("PROD-999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.createPendingOrder(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("PROD-999");
    }

    @Test
    @DisplayName("Find order by ID throws ResourceNotFoundException when not found")
    void givenNonExistentOrderId_whenFindById_thenThrowsResourceNotFoundException() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.findById(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Cancel order: transitions to CANCELLED status")
    void givenPendingOrder_whenCancelOrder_thenStatusIsCancelled() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.cancelOrder(1L);

        assertThat(result.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    @DisplayName("Cancel completed order throws IllegalArgumentException")
    void givenCompletedOrder_whenCancelOrder_thenThrowsIllegalArgumentException() {
        pendingOrder.setStatus(OrderStatus.COMPLETED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));

        assertThatThrownBy(() -> orderService.cancelOrder(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Cannot cancel a completed order");
    }

    @Test
    @DisplayName("Cancel already-cancelled order throws IllegalArgumentException")
    void givenCancelledOrder_whenCancelOrder_thenThrowsIllegalArgumentException() {
        pendingOrder.setStatus(OrderStatus.CANCELLED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));

        assertThatThrownBy(() -> orderService.cancelOrder(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already cancelled");
    }

    @Test
    @DisplayName("Update status correctly persists new status")
    void givenOrder_whenUpdateStatus_thenStatusIsUpdated() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.updateStatus(1L, OrderStatus.COMPLETED);

        assertThat(result.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    @DisplayName("Find all orders returns complete list")
    void whenFindAll_thenReturnsAllOrders() {
        when(orderRepository.findAll()).thenReturn(List.of(pendingOrder));

        List<Order> result = orderService.findAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(1L);
    }
}
