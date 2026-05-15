package com.saga.pattern.common.enums;

/**
 * Represents the lifecycle states of an Order within the Saga.
 *
 * <p>State transition diagram:
 * <pre>
 *   PENDING ──► INVENTORY_RESERVED ──► PAYMENT_PROCESSED ──► SHIPPING_SCHEDULED ──► COMPLETED
 *      │               │                       │                       │
 *      └───────────────┴───────────────────────┴───────────────────────┴──► FAILED
 *                                                                           (after compensation)
 * </pre>
 */
public enum OrderStatus {

    /**
     * Order has been created but no saga steps have executed yet.
     */
    PENDING,

    /**
     * Inventory has been successfully reserved for this order.
     */
    INVENTORY_RESERVED,

    /**
     * Payment has been successfully processed for this order.
     */
    PAYMENT_PROCESSED,

    /**
     * Shipment has been scheduled; order is on its way.
     */
    SHIPPING_SCHEDULED,

    /**
     * All saga steps completed successfully. Order is fulfilled.
     */
    COMPLETED,

    /**
     * The saga failed and all compensating transactions have been executed.
     */
    FAILED,

    /**
     * Order has been manually cancelled by the customer or system.
     */
    CANCELLED
}
