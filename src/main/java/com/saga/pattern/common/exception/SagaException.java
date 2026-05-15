package com.saga.pattern.common.exception;

/**
 * Base exception for all Saga-related failures.
 *
 * <p>Thrown by the {@code OrderSagaOrchestrator} when a saga step fails
 * and compensation has been executed. Contains the original failure cause
 * for full stack trace visibility.
 */
public class SagaException extends RuntimeException {

    private final String sagaId;
    private final String failedStep;

    public SagaException(String message) {
        super(message);
        this.sagaId = null;
        this.failedStep = null;
    }

    public SagaException(String message, Throwable cause) {
        super(message, cause);
        this.sagaId = null;
        this.failedStep = null;
    }

    public SagaException(String sagaId, String failedStep, String message, Throwable cause) {
        super(message, cause);
        this.sagaId = sagaId;
        this.failedStep = failedStep;
    }

    public String getSagaId() {
        return sagaId;
    }

    public String getFailedStep() {
        return failedStep;
    }
}
