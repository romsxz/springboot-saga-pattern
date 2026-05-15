package com.saga.pattern.saga.step;

import com.saga.pattern.common.enums.FailureScenario;
import com.saga.pattern.common.enums.OrderStatus;
import com.saga.pattern.inventory.service.InventoryService;
import com.saga.pattern.order.model.Order;
import com.saga.pattern.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Saga Step 1: Reserve Inventory
 *
 * <p><strong>Execute:</strong> Checks available stock and reserves the
 * requested quantity. Updates order status to INVENTORY_RESERVED.
 *
 * <p><strong>Compensate:</strong> Releases the reservation, returning
 * units back to available stock. Updates order status to FAILED.
 *
 * <p><strong>Failure Simulation:</strong> Throws {@link IllegalStateException}
 * when the failure scenario is {@link FailureScenario#INVENTORY_FAILURE}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReserveInventoryStep implements SagaStep {

    private final InventoryService inventoryService;
    private final OrderService orderService;

    @Override
    public String getStepName() {
        return "RESERVE_INVENTORY";
    }

    @Override
    public void execute(Order order) throws Exception {
        log.info("[SAGA STEP 1] Reserving inventory for order: {}, product: {}, qty: {}",
                order.getId(), order.getProductId(), order.getQuantity());

        if (order.getFailureScenario() == FailureScenario.INVENTORY_FAILURE) {
            throw new IllegalStateException(
                    "Inventory reservation failed: Product '" + order.getProductId() +
                    "' is out of stock (simulated failure scenario)");
        }

        inventoryService.reserveStock(order.getProductId(), order.getQuantity());

        order.setStatus(OrderStatus.INVENTORY_RESERVED);
        orderService.save(order);

        log.info("[SAGA STEP 1] ✓ Inventory reserved successfully for order: {}", order.getId());
    }

    @Override
    public void compensate(Order order) {
        log.warn("[SAGA COMPENSATION] Releasing inventory reservation for order: {}", order.getId());
        try {
            inventoryService.releaseReservation(order.getProductId(), order.getQuantity());
            log.info("[SAGA COMPENSATION] ✓ Inventory released for order: {}", order.getId());
        } catch (Exception e) {
            log.error("[SAGA COMPENSATION] Failed to release inventory for order: {}. Manual intervention required.",
                    order.getId(), e);
        }
    }
}
