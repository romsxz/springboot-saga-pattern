package com.saga.pattern.common.enums;

/**
 * Represents the execution state of an individual step within a Saga transaction.
 */
public enum SagaStepStatus {

    /**
     * The step is currently being executed.
     */
    EXECUTING,

    /**
     * The step completed successfully.
     */
    COMPLETED,

    /**
     * The step failed; compensation will be triggered.
     */
    FAILED,

    /**
     * The compensating transaction for this step is being executed.
     */
    COMPENSATING,

    /**
     * The compensating transaction completed successfully.
     */
    COMPENSATED
}
