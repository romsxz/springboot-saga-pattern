package com.saga.pattern.saga.step;

import com.saga.pattern.common.enums.FailureScenario;
import com.saga.pattern.common.enums.OrderStatus;
import com.saga.pattern.order.model.Order;
import com.saga.pattern.order.service.OrderService;
import com.saga.pattern.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Saga Step 2: Process Payment
 *
 * <p><strong>Execute:</strong> Charges the customer for the order total.
 * Updates order status to PAYMENT_PROCESSED.
 *
 * <p><strong>Compensate:</strong> Issues a full refund. Inventory reservation
 * must also be compensated by the orchestrator (which handles Step 1's compensation).
 *
 * <p><strong>Failure Simulation:</strong> Throws {@link IllegalStateException}
 * when the failure scenario is {@link FailureScenario#PAYMENT_FAILURE}.
 * Compensation: inventory reservation is released by Step 1's compensate().
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessPaymentStep implements SagaStep {

    private final PaymentService paymentService;
    private final OrderService orderService;

    @Override
    public String getStepName() {
        return "PROCESS_PAYMENT";
    }

    @Override
    public void execute(Order order) throws Exception {
        log.info("[SAGA STEP 2] Processing payment for order: {}, amount: {}",
                order.getId(), order.getTotalAmount());

        if (order.getFailureScenario() == FailureScenario.PAYMENT_FAILURE) {
            throw new IllegalStateException(
                    "Payment processing failed: Customer '" + order.getCustomerId() +
                    "' payment was declined (simulated failure scenario)");
        }

        paymentService.processPayment(order, order.getSagaId());

        order.setStatus(OrderStatus.PAYMENT_PROCESSED);
        orderService.save(order);

        log.info("[SAGA STEP 2] ✓ Payment processed successfully for order: {}", order.getId());
    }

    @Override
    public void compensate(Order order) {
        log.warn("[SAGA COMPENSATION] Refunding payment for order: {}", order.getId());
        try {
            paymentService.refundPayment(order.getId());
            log.info("[SAGA COMPENSATION] ✓ Payment refunded for order: {}", order.getId());
        } catch (Exception e) {
            log.error("[SAGA COMPENSATION] Failed to refund payment for order: {}. Manual intervention required.",
                    order.getId(), e);
        }
    }
}
