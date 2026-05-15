package com.saga.pattern.saga.orchestrator;

import com.saga.pattern.common.enums.OrderStatus;
import com.saga.pattern.common.enums.SagaStatus;
import com.saga.pattern.common.enums.SagaStepStatus;
import com.saga.pattern.common.exception.SagaException;
import com.saga.pattern.inventory.service.InventoryService;
import com.saga.pattern.order.dto.CreateOrderRequest;
import com.saga.pattern.order.dto.OrderResponse;
import com.saga.pattern.order.model.Order;
import com.saga.pattern.order.service.OrderService;
import com.saga.pattern.saga.model.SagaStepLog;
import com.saga.pattern.saga.model.SagaTransaction;
import com.saga.pattern.saga.repository.SagaTransactionRepository;
import com.saga.pattern.saga.step.ProcessPaymentStep;
import com.saga.pattern.saga.step.ReserveInventoryStep;
import com.saga.pattern.saga.step.SagaStep;
import com.saga.pattern.saga.step.ScheduleShippingStep;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Central orchestrator for the Order Processing Saga.
 *
 * <p>This class implements the <strong>Orchestration-based Saga Pattern</strong>.
 * It coordinates the distributed transaction across three services:
 * Inventory → Payment → Shipping.
 *
 * <p><strong>Why Orchestration over Choreography?</strong>
 * <ul>
 *   <li>Single source of truth for the transaction state</li>
 *   <li>Explicit, readable flow — easier to debug and understand</li>
 *   <li>Centralized error handling and compensation logic</li>
 *   <li>Easier to implement timeouts and retry policies</li>
 *   <li>Better visibility for monitoring and observability tools</li>
 * </ul>
 *
 * <p><strong>Execution Flow:</strong>
 * <pre>
 *   Start Saga
 *       │
 *       ▼
 *   [Step 1] Reserve Inventory ──► SUCCESS ──► [Step 2] Process Payment ──► SUCCESS ──► [Step 3] Schedule Shipping ──► SUCCESS ──► COMPLETED
 *       │                                              │                                         │
 *       ▼ FAIL                                         ▼ FAIL                                    ▼ FAIL
 *   No compensation                         Compensate Step 1                       Compensate Step 2 → Step 1
 *   (nothing was done yet)                  (release inventory)                     (refund payment → release inventory)
 *       │                                              │                                         │
 *       └──────────────────────────────────────────────┴─────────────────────────────────────────┘
 *                                                      │
 *                                                 COMPENSATED
 * </pre>
 *
 * <p><strong>Key Design Decisions:</strong>
 * <ul>
 *   <li>Each step records a {@link SagaStepLog} for full auditability</li>
 *   <li>Compensation runs in reverse order (LIFO) to ensure correct rollback</li>
 *   <li>Each compensation is wrapped in try/catch to prevent compensation cascade failure</li>
 *   <li>The {@link SagaTransaction} entity provides a queryable audit record</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderSagaOrchestrator {

    private final OrderService orderService;
    private final SagaTransactionRepository sagaTransactionRepository;
    private final ReserveInventoryStep reserveInventoryStep;
    private final ProcessPaymentStep processPaymentStep;
    private final ScheduleShippingStep scheduleShippingStep;
    private final InventoryService inventoryService;

    /**
     * Entry point for the Order Processing Saga.
     *
     * <p>Creates the order, initializes the saga transaction, and executes
     * each step sequentially. On failure, triggers compensation in reverse order.
     *
     * <p><strong>No outer @Transactional here by design.</strong>
     * Each service method has its own transaction. An outer transaction would
     * roll back all DB changes (including the SagaTransaction audit record and
     * compensation records) on exception — the exact opposite of what Saga requires.
     * Each step's local transaction commits independently, so compensation records
     * persist even after a failure.
     *
     * @param request the order creation request
     * @return {@link OrderResponse} with the final order state
     * @throws SagaException if the saga fails (after compensation)
     */
    public OrderResponse startOrderSaga(CreateOrderRequest request) {
        String sagaId = "SAGA-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();

        log.info("═══════════════════════════════════════════════════");
        log.info("  STARTING SAGA: {}", sagaId);
        log.info("  Customer: {}, Product: {}, Qty: {}, Scenario: {}",
                request.getCustomerId(), request.getProductId(),
                request.getQuantity(), request.getFailureScenario());
        log.info("═══════════════════════════════════════════════════");

        // Step A: Create the order in PENDING state
        Order order = orderService.createPendingOrder(request);

        // Step B: Persist the saga transaction record
        SagaTransaction saga = SagaTransaction.builder()
                .sagaId(sagaId)
                .orderId(order.getId())
                .status(SagaStatus.STARTED)
                .build();
        saga = sagaTransactionRepository.save(saga);

        // Link the saga ID back to the order
        order.setSagaId(sagaId);
        order = orderService.save(order);

        // Step C: Define the ordered list of saga steps
        List<SagaStep> steps = List.of(
                reserveInventoryStep,
                processPaymentStep,
                scheduleShippingStep
        );

        // Step D: Execute steps, tracking completed ones for compensation
        List<SagaStep> completedSteps = new ArrayList<>();
        String failedStepName = null;
        String failureReason = null;

        try {
            for (SagaStep step : steps) {
                saga.setCurrentStep(step.getStepName());
                sagaTransactionRepository.save(saga);

                log.info("──────────────────────────────────────────────────");
                log.info("  Executing step: {}", step.getStepName());

                step.execute(order);
                completedSteps.add(step);

                // Refresh order from DB to get latest status
                order = orderService.findById(order.getId());

                recordStepLog(saga, step.getStepName(), SagaStepStatus.COMPLETED,
                        "Step executed successfully");
            }

            // Step E: All steps succeeded — finalize the saga
            order.setStatus(OrderStatus.COMPLETED);
            orderService.save(order);

            // Confirm the inventory sale (move from reserved → sold)
            inventoryService.confirmSale(order.getProductId(), order.getQuantity());

            saga.markCompleted();
            sagaTransactionRepository.save(saga);

            log.info("═══════════════════════════════════════════════════");
            log.info("  SAGA COMPLETED SUCCESSFULLY: {}", sagaId);
            log.info("  Order {} is COMPLETED", order.getId());
            log.info("═══════════════════════════════════════════════════");

        } catch (Exception ex) {
            failedStepName = saga.getCurrentStep();
            failureReason = ex.getMessage();

            log.error("═══════════════════════════════════════════════════");
            log.error("  SAGA STEP FAILED: {}", failedStepName);
            log.error("  Reason: {}", failureReason);
            log.error("  Triggering compensation for {} completed steps...", completedSteps.size());
            log.error("═══════════════════════════════════════════════════");

            recordStepLog(saga, failedStepName, SagaStepStatus.FAILED, failureReason);
            saga.setStatus(SagaStatus.COMPENSATING);
            sagaTransactionRepository.save(saga);

            // Step F: Run compensating transactions in REVERSE order (LIFO)
            List<SagaStep> stepsToCompensate = new ArrayList<>(completedSteps);
            Collections.reverse(stepsToCompensate);

            int compensationCount = 0;
            for (SagaStep completedStep : stepsToCompensate) {
                log.warn("  Compensating step: {}", completedStep.getStepName());
                try {
                    completedStep.compensate(order);
                    compensationCount++;
                    recordStepLog(saga, completedStep.getStepName(), SagaStepStatus.COMPENSATED,
                            "Compensation executed successfully");
                } catch (Exception compensationEx) {
                    log.error("  COMPENSATION FAILED for step: {}! Reason: {}",
                            completedStep.getStepName(), compensationEx.getMessage());
                    recordStepLog(saga, completedStep.getStepName(), SagaStepStatus.FAILED,
                            "Compensation failed: " + compensationEx.getMessage());
                }
            }

            // Step G: Update final saga and order state
            order.setStatus(OrderStatus.FAILED);
            orderService.save(order);

            saga.setCompensationCount(compensationCount);
            saga.markCompensated(failedStepName, failureReason);
            sagaTransactionRepository.save(saga);

            log.error("  SAGA COMPENSATED: {} step(s) rolled back", compensationCount);
            log.error("═══════════════════════════════════════════════════");

            throw new SagaException(sagaId, failedStepName,
                    "Order saga failed at step '" + failedStepName + "': " + failureReason, ex);
        }

        return OrderResponse.from(order);
    }

    private void recordStepLog(SagaTransaction saga, String stepName,
                                SagaStepStatus status, String details) {
        SagaStepLog stepLog = SagaStepLog.builder()
                .sagaId(saga.getSagaId())
                .stepName(stepName)
                .stepStatus(status)
                .details(details)
                .build();
        saga.addStepLog(stepLog);
        sagaTransactionRepository.save(saga);
    }
}
