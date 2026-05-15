package com.saga.pattern.saga;

import com.saga.pattern.common.enums.FailureScenario;
import com.saga.pattern.common.enums.OrderStatus;
import com.saga.pattern.common.enums.PaymentStatus;
import com.saga.pattern.order.model.Order;
import com.saga.pattern.order.service.OrderService;
import com.saga.pattern.payment.model.Payment;
import com.saga.pattern.payment.service.PaymentService;
import com.saga.pattern.saga.step.ProcessPaymentStep;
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
 * Unit tests for {@link ProcessPaymentStep}.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ProcessPaymentStep Tests")
class ProcessPaymentStepTest {

    @Mock private PaymentService paymentService;
    @Mock private OrderService orderService;

    @InjectMocks
    private ProcessPaymentStep step;

    private Order order;

    @BeforeEach
    void setUp() {
        order = Order.builder()
                .id(1L).customerId("CUST-001").productId("PROD-001")
                .totalAmount(new BigDecimal("4999.98"))
                .status(OrderStatus.INVENTORY_RESERVED)
                .sagaId("SAGA-001")
                .failureScenario(FailureScenario.NONE)
                .build();
    }

    @Test
    @DisplayName("Execute: processes payment and updates order status to PAYMENT_PROCESSED")
    void givenNoneScenario_whenExecute_thenPaymentProcessedAndStatusUpdated() throws Exception {
        Payment payment = Payment.builder().id(1L).status(PaymentStatus.COMPLETED).build();
        when(paymentService.processPayment(any(), eq("SAGA-001"))).thenReturn(payment);
        when(orderService.save(any())).thenReturn(order);

        step.execute(order);

        verify(paymentService).processPayment(order, "SAGA-001");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAYMENT_PROCESSED);
    }

    @Test
    @DisplayName("Execute: throws when PAYMENT_FAILURE scenario is set")
    void givenPaymentFailureScenario_whenExecute_thenThrowsIllegalStateException() {
        order.setFailureScenario(FailureScenario.PAYMENT_FAILURE);

        assertThatThrownBy(() -> step.execute(order))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("payment was declined");

        verify(paymentService, never()).processPayment(any(), any());
    }

    @Test
    @DisplayName("Compensate: calls refundPayment without throwing")
    void whenCompensate_thenRefundCalled() {
        step.compensate(order);

        verify(paymentService).refundPayment(1L);
    }

    @Test
    @DisplayName("Compensate: swallows exception to allow remaining compensations to run")
    void givenRefundFailure_whenCompensate_thenNoExceptionPropagates() {
        doThrow(new RuntimeException("Gateway down")).when(paymentService).refundPayment(anyLong());

        assertThatCode(() -> step.compensate(order)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Step name is PROCESS_PAYMENT")
    void whenGetStepName_thenReturnsCorrectName() {
        assertThat(step.getStepName()).isEqualTo("PROCESS_PAYMENT");
    }
}
