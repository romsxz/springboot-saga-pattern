package com.saga.pattern.order.dto;

import com.saga.pattern.common.enums.FailureScenario;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

/**
 * Request DTO for creating a new order and triggering the Saga orchestration.
 */
@Data
@Schema(description = "Request payload to create a new order. This triggers the full Saga transaction.")
public class CreateOrderRequest {

    @NotBlank(message = "Customer ID is required")
    @Schema(description = "Unique customer identifier", example = "CUST-001")
    private String customerId;

    @NotBlank(message = "Product ID is required")
    @Schema(description = "Product identifier from inventory", example = "PROD-001",
            allowableValues = {"PROD-001", "PROD-002", "PROD-003", "PROD-004", "PROD-005"})
    private String productId;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    @Max(value = 100, message = "Quantity cannot exceed 100 per order")
    @Schema(description = "Number of units to order", example = "2")
    private Integer quantity;

    @NotBlank(message = "Delivery address is required")
    @Schema(
        description = "Delivery address. Use 'INVALID_ADDRESS' to trigger shipping failure scenario.",
        example = "123 Main Street, New York, NY 10001"
    )
    private String deliveryAddress;

    @Schema(
        description = "Simulate a specific failure scenario to observe saga compensation. " +
                      "NONE=success, INVENTORY_FAILURE=out of stock, PAYMENT_FAILURE=payment declined, " +
                      "SHIPPING_FAILURE=invalid address (triggers payment refund + inventory release)",
        example = "NONE",
        defaultValue = "NONE"
    )
    private FailureScenario failureScenario = FailureScenario.NONE;
}
