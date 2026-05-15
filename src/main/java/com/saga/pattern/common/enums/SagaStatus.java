package com.saga.pattern.common.enums;

/**
 * Represents the overall status of a Saga transaction.
 *
 * <p>The Saga coordinator tracks these states to provide full visibility
 * into the distributed transaction lifecycle. This is critical for
 * debugging, monitoring, and audit purposes in production systems.
 */
public enum SagaStatus {

    /**
     * Saga has been initiated; steps are beginning to execute.
     */
    STARTED,

    /**
     * All saga steps have completed successfully.
     */
    COMPLETED,

    /**
     * A step failed; the orchestrator is now running compensating transactions.
     */
    COMPENSATING,

    /**
     * All compensating transactions have executed; the system is back to a
     * consistent state (equivalent to rolling back a distributed transaction).
     */
    COMPENSATED,

    /**
     * Compensation itself failed. This requires manual intervention.
     * In production, this would trigger alerts and the Dead Letter Queue.
     */
    COMPENSATION_FAILED
}
