package com.saga.pattern.order.dto;

import com.saga.pattern.common.enums.FailureScenario;
import com.saga.pattern.common.enums.OrderStatus;
import com.saga.pattern.order.model.Order;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response DTO representing an Order with its current saga status.
 */
@Data
@Schema(description = "Order details including current saga execution status")
public class OrderResponse {

    @Schema(description = "Unique order identifier", example = "1")
    private Long id;

    @Schema(description = "Customer who placed the order", example = "CUST-001")
    private String customerId;

    @Schema(description = "Product ordered", example = "PROD-001")
    private String productId;

    @Schema(description = "Product name", example = "MacBook Pro 16\"")
    private String productName;

    @Schema(description = "Units ordered", example = "2")
    private Integer quantity;

    @Schema(description = "Price per unit", example = "1299.99")
    private BigDecimal unitPrice;

    @Schema(description = "Total order amount", example = "2599.98")
    private BigDecimal totalAmount;

    @Schema(description = "Delivery address")
    private String deliveryAddress;

    @Schema(description = "Current order status reflecting the saga step completed")
    private OrderStatus status;

    @Schema(description = "Associated saga transaction ID for tracking")
    private String sagaId;

    @Schema(description = "Failure scenario used (for demo purposes)")
    private FailureScenario failureScenario;

    @Schema(description = "Order creation timestamp")
    private LocalDateTime createdAt;

    @Schema(description = "Last update timestamp")
    private LocalDateTime updatedAt;

    public static OrderResponse from(Order order) {
        OrderResponse response = new OrderResponse();
        response.setId(order.getId());
        response.setCustomerId(order.getCustomerId());
        response.setProductId(order.getProductId());
        response.setProductName(order.getProductName());
        response.setQuantity(order.getQuantity());
        response.setUnitPrice(order.getUnitPrice());
        response.setTotalAmount(order.getTotalAmount());
        response.setDeliveryAddress(order.getDeliveryAddress());
        response.setStatus(order.getStatus());
        response.setSagaId(order.getSagaId());
        response.setFailureScenario(order.getFailureScenario());
        response.setCreatedAt(order.getCreatedAt());
        response.setUpdatedAt(order.getUpdatedAt());
        return response;
    }
}
