package com.saga.pattern.saga;

import com.saga.pattern.common.enums.FailureScenario;
import com.saga.pattern.common.enums.OrderStatus;
import com.saga.pattern.common.enums.SagaStatus;
import com.saga.pattern.common.exception.SagaException;
import com.saga.pattern.inventory.service.InventoryService;
import com.saga.pattern.order.dto.CreateOrderRequest;
import com.saga.pattern.order.dto.OrderResponse;
import com.saga.pattern.order.model.Order;
import com.saga.pattern.order.service.OrderService;
import com.saga.pattern.saga.model.SagaTransaction;
import com.saga.pattern.saga.orchestrator.OrderSagaOrchestrator;
import com.saga.pattern.saga.repository.SagaTransactionRepository;
import com.saga.pattern.saga.step.ProcessPaymentStep;
import com.saga.pattern.saga.step.ReserveInventoryStep;
import com.saga.pattern.saga.step.ScheduleShippingStep;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the {@link OrderSagaOrchestrator}.
 *
 * <p>These tests verify the core saga orchestration logic:
 * <ul>
 *   <li>Happy path: all 3 steps execute successfully</li>
 *   <li>Step 1 failure: no compensation needed</li>
 *   <li>Step 2 failure: Step 1 compensation (inventory release)</li>
 *   <li>Step 3 failure: Step 2 + Step 1 compensation (refund + inventory release)</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("OrderSagaOrchestrator Tests")
class OrderSagaOrchestratorTest {

    @Mock private OrderService orderService;
    @Mock private SagaTransactionRepository sagaTransactionRepository;
    @Mock private ReserveInventoryStep reserveInventoryStep;
    @Mock private ProcessPaymentStep processPaymentStep;
    @Mock private ScheduleShippingStep scheduleShippingStep;
    @Mock private InventoryService inventoryService;

    @InjectMocks
    private OrderSagaOrchestrator orchestrator;

    private Order pendingOrder;
    private SagaTransaction sagaTransaction;
    private CreateOrderRequest request;

    @BeforeEach
    void setUp() {
        pendingOrder = Order.builder()
                .id(1L)
                .customerId("CUST-001")
                .productId("PROD-001")
                .productName("MacBook Pro")
                .quantity(2)
                .unitPrice(new BigDecimal("2499.99"))
                .totalAmount(new BigDecimal("4999.98"))
                .deliveryAddress("123 Main St, NY")
                .status(OrderStatus.PENDING)
                .failureScenario(FailureScenario.NONE)
                .build();

        sagaTransaction = SagaTransaction.builder()
                .sagaId("SAGA-TEST-001")
                .orderId(1L)
                .status(SagaStatus.STARTED)
                .build();

        request = new CreateOrderRequest();
        request.setCustomerId("CUST-001");
        request.setProductId("PROD-001");
        request.setQuantity(2);
        request.setDeliveryAddress("123 Main St, NY");
        request.setFailureScenario(FailureScenario.NONE);
    }

    // ──────────────────────────────────────────────
    // Happy Path
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Happy Path: All 3 saga steps complete successfully → Order COMPLETED")
    void givenValidOrder_whenSagaExecutes_thenAllStepsCompleteAndOrderIsCompleted() throws Exception {
        // Arrange
        Order completedOrder = Order.builder()
                .id(1L).customerId("CUST-001").productId("PROD-001")
                .productName("MacBook Pro").quantity(2)
                .unitPrice(new BigDecimal("2499.99"))
                .totalAmount(new BigDecimal("4999.98"))
                .deliveryAddress("123 Main St, NY")
                .status(OrderStatus.COMPLETED)
                .sagaId("SAGA-TEST-001")
                .failureScenario(FailureScenario.NONE)
                .build();

        when(orderService.createPendingOrder(any())).thenReturn(pendingOrder);
        when(sagaTransactionRepository.save(any())).thenReturn(sagaTransaction);
        when(orderService.save(any())).thenReturn(pendingOrder);
        when(orderService.findById(1L)).thenReturn(completedOrder);
        when(reserveInventoryStep.getStepName()).thenReturn("RESERVE_INVENTORY");
        when(processPaymentStep.getStepName()).thenReturn("PROCESS_PAYMENT");
        when(scheduleShippingStep.getStepName()).thenReturn("SCHEDULE_SHIPPING");

        // Act
        OrderResponse response = orchestrator.startOrderSaga(request);

        // Assert
        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo(OrderStatus.COMPLETED);

        verify(reserveInventoryStep).execute(any(Order.class));
        verify(processPaymentStep).execute(any(Order.class));
        verify(scheduleShippingStep).execute(any(Order.class));

        verify(reserveInventoryStep, never()).compensate(any());
        verify(processPaymentStep, never()).compensate(any());
        verify(scheduleShippingStep, never()).compensate(any());

        verify(inventoryService).confirmSale(eq("PROD-001"), eq(2));
    }

    // ──────────────────────────────────────────────
    // Inventory Failure (Step 1)
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Inventory Failure: Step 1 fails → SagaException thrown, no compensations run")
    void givenInventoryFailure_whenSagaExecutes_thenNoCompensationsRun() throws Exception {
        // Arrange
        when(orderService.createPendingOrder(any())).thenReturn(pendingOrder);
        when(sagaTransactionRepository.save(any())).thenReturn(sagaTransaction);
        when(orderService.save(any())).thenReturn(pendingOrder);
        when(orderService.findById(1L)).thenReturn(pendingOrder);
        when(reserveInventoryStep.getStepName()).thenReturn("RESERVE_INVENTORY");
        when(processPaymentStep.getStepName()).thenReturn("PROCESS_PAYMENT");
        when(scheduleShippingStep.getStepName()).thenReturn("SCHEDULE_SHIPPING");

        doThrow(new IllegalStateException("Out of stock"))
                .when(reserveInventoryStep).execute(any(Order.class));

        // Act & Assert
        assertThatThrownBy(() -> orchestrator.startOrderSaga(request))
                .isInstanceOf(SagaException.class)
                .hasMessageContaining("RESERVE_INVENTORY");

        // Step 1 failed before completing, so NO compensations should run
        verify(reserveInventoryStep, never()).compensate(any());
        verify(processPaymentStep, never()).execute(any());
        verify(processPaymentStep, never()).compensate(any());
        verify(scheduleShippingStep, never()).execute(any());
        verify(scheduleShippingStep, never()).compensate(any());
    }

    // ──────────────────────────────────────────────
    // Payment Failure (Step 2)
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Payment Failure: Step 2 fails → compensates Step 1 (inventory released)")
    void givenPaymentFailure_whenSagaExecutes_thenInventoryCompensationRuns() throws Exception {
        // Arrange
        when(orderService.createPendingOrder(any())).thenReturn(pendingOrder);
        when(sagaTransactionRepository.save(any())).thenReturn(sagaTransaction);
        when(orderService.save(any())).thenReturn(pendingOrder);
        when(orderService.findById(1L)).thenReturn(pendingOrder);
        when(reserveInventoryStep.getStepName()).thenReturn("RESERVE_INVENTORY");
        when(processPaymentStep.getStepName()).thenReturn("PROCESS_PAYMENT");
        when(scheduleShippingStep.getStepName()).thenReturn("SCHEDULE_SHIPPING");

        doNothing().when(reserveInventoryStep).execute(any(Order.class));
        doThrow(new IllegalStateException("Payment declined"))
                .when(processPaymentStep).execute(any(Order.class));

        // Act & Assert
        assertThatThrownBy(() -> orchestrator.startOrderSaga(request))
                .isInstanceOf(SagaException.class)
                .hasMessageContaining("PROCESS_PAYMENT");

        // Step 1 completed, so it must be compensated
        verify(reserveInventoryStep).compensate(any(Order.class));

        // Step 2 failed, so no compensation for it
        verify(processPaymentStep, never()).compensate(any());

        // Step 3 never ran
        verify(scheduleShippingStep, never()).execute(any());
        verify(scheduleShippingStep, never()).compensate(any());
    }

    // ──────────────────────────────────────────────
    // Shipping Failure (Step 3) — Full Compensation
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("Shipping Failure: Step 3 fails → compensates Step 2 (refund) AND Step 1 (inventory)")
    void givenShippingFailure_whenSagaExecutes_thenBothPaymentAndInventoryCompensationsRun() throws Exception {
        // Arrange
        when(orderService.createPendingOrder(any())).thenReturn(pendingOrder);
        when(sagaTransactionRepository.save(any())).thenReturn(sagaTransaction);
        when(orderService.save(any())).thenReturn(pendingOrder);
        when(orderService.findById(1L)).thenReturn(pendingOrder);
        when(reserveInventoryStep.getStepName()).thenReturn("RESERVE_INVENTORY");
        when(processPaymentStep.getStepName()).thenReturn("PROCESS_PAYMENT");
        when(scheduleShippingStep.getStepName()).thenReturn("SCHEDULE_SHIPPING");

        doNothing().when(reserveInventoryStep).execute(any(Order.class));
        doNothing().when(processPaymentStep).execute(any(Order.class));
        doThrow(new IllegalStateException("Cannot deliver to invalid address"))
                .when(scheduleShippingStep).execute(any(Order.class));

        // Act & Assert
        assertThatThrownBy(() -> orchestrator.startOrderSaga(request))
                .isInstanceOf(SagaException.class)
                .hasMessageContaining("SCHEDULE_SHIPPING");

        // Steps 1 and 2 completed → both must be compensated
        // Compensation runs in REVERSE order: Step 2 first, then Step 1
        verify(processPaymentStep).compensate(any(Order.class));
        verify(reserveInventoryStep).compensate(any(Order.class));

        // Step 3 failed → no compensation for it
        verify(scheduleShippingStep, never()).compensate(any());
    }

    // ──────────────────────────────────────────────
    // SagaException structure
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("SagaException contains sagaId and failedStep for observability")
    void givenFailure_whenSagaThrows_thenExceptionContainsContextualInfo() throws Exception {
        // Arrange
        when(orderService.createPendingOrder(any())).thenReturn(pendingOrder);
        when(sagaTransactionRepository.save(any())).thenReturn(sagaTransaction);
        when(orderService.save(any())).thenReturn(pendingOrder);
        when(orderService.findById(1L)).thenReturn(pendingOrder);
        when(reserveInventoryStep.getStepName()).thenReturn("RESERVE_INVENTORY");
        when(processPaymentStep.getStepName()).thenReturn("PROCESS_PAYMENT");
        when(scheduleShippingStep.getStepName()).thenReturn("SCHEDULE_SHIPPING");

        doNothing().when(reserveInventoryStep).execute(any());
        doThrow(new IllegalStateException("Declined")).when(processPaymentStep).execute(any());

        // Act
        try {
            orchestrator.startOrderSaga(request);
            fail("Expected SagaException to be thrown");
        } catch (SagaException ex) {
            // Assert
            assertThat(ex.getSagaId()).isNotNull().startsWith("SAGA-");
            assertThat(ex.getFailedStep()).isEqualTo("PROCESS_PAYMENT");
            assertThat(ex.getMessage()).contains("PROCESS_PAYMENT");
        }
    }

    @Test
    @DisplayName("Compensation failure is logged but does not prevent other compensations from running")
    void givenCompensationFailure_whenCompensating_thenRemainingCompensationsContinue() throws Exception {
        // Arrange
        when(orderService.createPendingOrder(any())).thenReturn(pendingOrder);
        when(sagaTransactionRepository.save(any())).thenReturn(sagaTransaction);
        when(orderService.save(any())).thenReturn(pendingOrder);
        when(orderService.findById(1L)).thenReturn(pendingOrder);
        when(reserveInventoryStep.getStepName()).thenReturn("RESERVE_INVENTORY");
        when(processPaymentStep.getStepName()).thenReturn("PROCESS_PAYMENT");
        when(scheduleShippingStep.getStepName()).thenReturn("SCHEDULE_SHIPPING");

        doNothing().when(reserveInventoryStep).execute(any());
        doNothing().when(processPaymentStep).execute(any());
        doThrow(new IllegalStateException("Shipping failed")).when(scheduleShippingStep).execute(any());

        // Simulate payment refund itself failing
        doThrow(new RuntimeException("Refund gateway unavailable")).when(processPaymentStep).compensate(any());

        // Act - even though processPaymentStep compensation fails, reserveInventoryStep should still run
        assertThatThrownBy(() -> orchestrator.startOrderSaga(request))
                .isInstanceOf(SagaException.class);

        // Assert: both compensations were attempted
        verify(processPaymentStep).compensate(any(Order.class));
        verify(reserveInventoryStep).compensate(any(Order.class));
    }
}
