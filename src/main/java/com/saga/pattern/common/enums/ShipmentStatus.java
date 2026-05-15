package com.saga.pattern.common.enums;

/**
 * Represents the lifecycle states of a Shipment.
 */
public enum ShipmentStatus {

    /**
     * Shipment has been scheduled but not yet dispatched.
     */
    SCHEDULED,

    /**
     * Package has been dispatched from the warehouse.
     */
    DISPATCHED,

    /**
     * Package is in transit to the delivery address.
     */
    IN_TRANSIT,

    /**
     * Package has been delivered to the customer.
     */
    DELIVERED,

    /**
     * Shipment was cancelled as part of a saga compensation.
     */
    CANCELLED,

    /**
     * Shipment scheduling failed (invalid address, carrier issue, etc.).
     */
    FAILED
}
