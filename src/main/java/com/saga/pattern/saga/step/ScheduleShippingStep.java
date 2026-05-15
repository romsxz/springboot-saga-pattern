package com.saga.pattern.saga.step;

import com.saga.pattern.common.enums.FailureScenario;
import com.saga.pattern.common.enums.OrderStatus;
import com.saga.pattern.order.model.Order;
import com.saga.pattern.order.service.OrderService;
import com.saga.pattern.shipping.service.ShippingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Saga Step 3: Schedule Shipping (Final Step)
 *
 * <p><strong>Execute:</strong> Schedules a shipment with the carrier for the order.
 * Updates order status to SHIPPING_SCHEDULED.
 *
 * <p><strong>Compensate:</strong> Cancels the scheduled shipment.
 * The orchestrator also compensates Step 2 (refund) and Step 1 (release inventory).
 *
 * <p><strong>This is the most illustrative failure scenario:</strong>
 * When SHIPPING_FAILURE is set, all three compensations run:
 * <ol>
 *   <li>Cancel shipment (Step 3 compensation)</li>
 *   <li>Refund payment (Step 2 compensation)</li>
 *   <li>Release inventory (Step 1 compensation)</li>
 * </ol>
 *
 * <p><strong>Failure Simulation:</strong> Throws {@link IllegalStateException}
 * when the failure scenario is {@link FailureScenario#SHIPPING_FAILURE}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScheduleShippingStep implements SagaStep {

    private final ShippingService shippingService;
    private final OrderService orderService;

    @Override
    public String getStepName() {
        return "SCHEDULE_SHIPPING";
    }

    @Override
    public void execute(Order order) throws Exception {
        log.info("[SAGA STEP 3] Scheduling shipment for order: {} to: {}",
                order.getId(), order.getDeliveryAddress());

        if (order.getFailureScenario() == FailureScenario.SHIPPING_FAILURE) {
            throw new IllegalStateException(
                    "Shipping failed: Cannot deliver to address '" + order.getDeliveryAddress() +
                    "' (simulated failure scenario). This will trigger full compensation: " +
                    "payment refund + inventory release.");
        }

        shippingService.scheduleShipment(order, order.getSagaId());

        order.setStatus(OrderStatus.SHIPPING_SCHEDULED);
        orderService.save(order);

        log.info("[SAGA STEP 3] ✓ Shipment scheduled successfully for order: {}", order.getId());
    }

    @Override
    public void compensate(Order order) {
        log.warn("[SAGA COMPENSATION] Cancelling shipment for order: {}", order.getId());
        try {
            shippingService.cancelShipment(order.getId());
            log.info("[SAGA COMPENSATION] ✓ Shipment cancelled for order: {}", order.getId());
        } catch (Exception e) {
            log.error("[SAGA COMPENSATION] Failed to cancel shipment for order: {}. Manual intervention required.",
                    order.getId(), e);
        }
    }
}
