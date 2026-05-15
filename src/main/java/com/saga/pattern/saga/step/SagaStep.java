package com.saga.pattern.saga.step;

import com.saga.pattern.order.model.Order;

/**
 * Defines the contract for every step in a Saga transaction.
 *
 * <p>This is the heart of the Saga Pattern. Every participant service
 * must implement both a forward transaction ({@link #execute}) and a
 * compensating transaction ({@link #compensate}).
 *
 * <p><strong>Execute:</strong> The forward action that moves the saga forward.
 * If it succeeds, the orchestrator proceeds to the next step.
 * If it fails (throws), the orchestrator triggers compensation.
 *
 * <p><strong>Compensate:</strong> The rollback action that undoes the effect
 * of a successful {@link #execute}. It is ONLY called if a LATER step fails.
 * Compensation must be idempotent — safe to call multiple times.
 *
 * <p><strong>Idempotency Rule:</strong> Both execute and compensate should
 * be idempotent. If compensation fails midway and is retried, it must not
 * leave the system in an inconsistent state.
 */
public interface SagaStep {

    /**
     * Returns the human-readable name of this step (used in logging and audit trail).
     */
    String getStepName();

    /**
     * Executes the forward transaction for this saga step.
     *
     * @param order the order being processed in this saga
     * @throws Exception if the step fails; triggers saga compensation
     */
    void execute(Order order) throws Exception;

    /**
     * Executes the compensating transaction to undo this step's effects.
     *
     * <p>Called only if a SUBSEQUENT step fails. Must be:
     * <ul>
     *   <li>Idempotent: safe to retry multiple times</li>
     *   <li>Best-effort: log failures but don't re-throw if compensation itself fails</li>
     * </ul>
     *
     * @param order the order whose effects should be undone
     */
    void compensate(Order order);
}
