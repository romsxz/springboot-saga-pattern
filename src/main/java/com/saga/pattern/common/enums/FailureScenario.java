package com.saga.pattern.common.enums;

/**
 * Predefined failure scenarios to demonstrate saga compensation flows.
 *
 * <p>Used in {@code CreateOrderRequest} to simulate different failure points
 * in the saga execution. This allows developers to explore all code paths
 * via Swagger UI without writing custom test data.
 *
 * <ul>
 *   <li>{@link #NONE} - Happy path; all steps succeed</li>
 *   <li>{@link #INVENTORY_FAILURE} - Step 1 fails; no compensation needed</li>
 *   <li>{@link #PAYMENT_FAILURE} - Step 2 fails; inventory reservation compensated</li>
 *   <li>{@link #SHIPPING_FAILURE} - Step 3 fails; payment refunded + inventory released</li>
 * </ul>
 */
public enum FailureScenario {
    NONE,
    INVENTORY_FAILURE,
    PAYMENT_FAILURE,
    SHIPPING_FAILURE
}
