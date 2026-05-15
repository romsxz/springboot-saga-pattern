package com.saga.pattern.saga;

import com.saga.pattern.common.enums.FailureScenario;
import com.saga.pattern.common.enums.OrderStatus;
import com.saga.pattern.common.enums.ShipmentStatus;
import com.saga.pattern.order.model.Order;
import com.saga.pattern.order.service.OrderService;
import com.saga.pattern.saga.step.ScheduleShippingStep;
import com.saga.pattern.shipping.model.Shipment;
import com.saga.pattern.shipping.service.ShippingService;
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
 * Unit tests for {@link ScheduleShippingStep}.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ScheduleShippingStep Tests")
class ScheduleShippingStepTest {

    @Mock private ShippingService shippingService;
    @Mock private OrderService orderService;

    @InjectMocks
    private ScheduleShippingStep step;

    private Order order;

    @BeforeEach
    void setUp() {
        order = Order.builder()
                .id(1L).customerId("CUST-001").productId("PROD-001")
                .totalAmount(new BigDecimal("4999.98"))
                .deliveryAddress("123 Main St, NY")
                .status(OrderStatus.PAYMENT_PROCESSED)
                .sagaId("SAGA-001")
                .failureScenario(FailureScenario.NONE)
                .build();
    }

    @Test
    @DisplayName("Execute: schedules shipment and updates order status to SHIPPING_SCHEDULED")
    void givenNoneScenario_whenExecute_thenShipmentScheduledAndStatusUpdated() throws Exception {
        Shipment shipment = Shipment.builder().id(1L).status(ShipmentStatus.SCHEDULED)
                .trackingNumber("TRACK-ABC123").build();
        when(shippingService.scheduleShipment(any(), eq("SAGA-001"))).thenReturn(shipment);
        when(orderService.save(any())).thenReturn(order);

        step.execute(order);

        verify(shippingService).scheduleShipment(order, "SAGA-001");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SHIPPING_SCHEDULED);
    }

    @Test
    @DisplayName("Execute: throws when SHIPPING_FAILURE scenario is set")
    void givenShippingFailureScenario_whenExecute_thenThrowsIllegalStateException() {
        order.setFailureScenario(FailureScenario.SHIPPING_FAILURE);

        assertThatThrownBy(() -> step.execute(order))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Shipping failed");

        verify(shippingService, never()).scheduleShipment(any(), any());
    }

    @Test
    @DisplayName("Compensate: calls cancelShipment without throwing")
    void whenCompensate_thenCancelShipmentCalled() {
        step.compensate(order);

        verify(shippingService).cancelShipment(1L);
    }

    @Test
    @DisplayName("Compensate: swallows exception to allow remaining compensations to run")
    void givenCancelFailure_whenCompensate_thenNoExceptionPropagates() {
        doThrow(new RuntimeException("Carrier API down")).when(shippingService).cancelShipment(anyLong());

        assertThatCode(() -> step.compensate(order)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Step name is SCHEDULE_SHIPPING")
    void whenGetStepName_thenReturnsCorrectName() {
        assertThat(step.getStepName()).isEqualTo("SCHEDULE_SHIPPING");
    }
}
