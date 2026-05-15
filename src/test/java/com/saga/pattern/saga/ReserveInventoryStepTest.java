package com.saga.pattern.saga;

import com.saga.pattern.common.enums.FailureScenario;
import com.saga.pattern.common.enums.OrderStatus;
import com.saga.pattern.inventory.model.Inventory;
import com.saga.pattern.inventory.service.InventoryService;
import com.saga.pattern.order.model.Order;
import com.saga.pattern.order.service.OrderService;
import com.saga.pattern.saga.step.ReserveInventoryStep;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ReserveInventoryStep}.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ReserveInventoryStep Tests")
class ReserveInventoryStepTest {

    @Mock private InventoryService inventoryService;
    @Mock private OrderService orderService;

    @InjectMocks
    private ReserveInventoryStep step;

    private Order order;

    @BeforeEach
    void setUp() {
        order = Order.builder()
                .id(1L).customerId("CUST-001").productId("PROD-001")
                .quantity(5).totalAmount(new BigDecimal("249.95"))
                .status(OrderStatus.PENDING)
                .failureScenario(FailureScenario.NONE)
                .build();
    }

    @Test
    @DisplayName("Execute: reserves stock and updates order status to INVENTORY_RESERVED")
    void givenNoneScenario_whenExecute_thenStockReservedAndStatusUpdated() throws Exception {
        Inventory inventory = Inventory.builder().productId("PROD-001")
                .availableQuantity(50).reservedQuantity(0).build();
        when(inventoryService.reserveStock("PROD-001", 5)).thenReturn(inventory);
        when(orderService.save(any())).thenReturn(order);

        step.execute(order);

        verify(inventoryService).reserveStock("PROD-001", 5);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.INVENTORY_RESERVED);
    }

    @Test
    @DisplayName("Execute: throws when INVENTORY_FAILURE scenario is set")
    void givenInventoryFailureScenario_whenExecute_thenThrowsIllegalStateException() {
        order.setFailureScenario(FailureScenario.INVENTORY_FAILURE);

        assertThatThrownBy(() -> step.execute(order))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("out of stock");

        verify(inventoryService, never()).reserveStock(any(), anyInt());
    }

    @Test
    @DisplayName("Compensate: releases stock reservation without throwing")
    void givenReservedStock_whenCompensate_thenReleaseReservationCalled() {
        step.compensate(order);

        verify(inventoryService).releaseReservation("PROD-001", 5);
    }

    @Test
    @DisplayName("Compensate: swallows exception to allow remaining compensations to run")
    void givenReleaseFailure_whenCompensate_thenNoExceptionPropagates() {
        doThrow(new RuntimeException("Release failed")).when(inventoryService)
                .releaseReservation(any(), anyInt());

        assertThatCode(() -> step.compensate(order)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Step name is RESERVE_INVENTORY")
    void whenGetStepName_thenReturnsCorrectName() {
        assertThat(step.getStepName()).isEqualTo("RESERVE_INVENTORY");
    }
}
