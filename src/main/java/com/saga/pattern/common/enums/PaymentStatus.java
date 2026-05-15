package com.saga.pattern.common.enums;

/**
 * Represents the lifecycle states of a Payment transaction.
 */
public enum PaymentStatus {

    /**
     * Payment has been initiated but not yet processed.
     */
    PENDING,

    /**
     * Payment was successfully charged.
     */
    COMPLETED,

    /**
     * Payment processing failed (insufficient funds, card declined, etc.).
     */
    FAILED,

    /**
     * Payment was successfully refunded as part of saga compensation.
     */
    REFUNDED
}
