package com.saga.pattern.order.controller;

import com.saga.pattern.common.enums.OrderStatus;
import com.saga.pattern.order.dto.CreateOrderRequest;
import com.saga.pattern.order.dto.OrderResponse;
import com.saga.pattern.order.service.OrderService;
import com.saga.pattern.saga.orchestrator.OrderSagaOrchestrator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * REST API for Order management and Saga orchestration.
 *
 * <p>The {@code POST /api/orders} endpoint is the primary entry point
 * that triggers the full Saga transaction across all participant services.
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(
    name = "Order Management",
    description = "Core API for creating orders and triggering the Saga orchestration. " +
                  "Use the failureScenario field to test different compensation flows."
)
public class OrderController {

    private final OrderSagaOrchestrator orchestrator;
    private final OrderService orderService;

    @PostMapping
    @Operation(
        summary = "Create Order (Triggers Saga)",
        description = """
            **This is the main Saga entry point.**
            
            Creates an order and triggers the distributed transaction orchestration:
            
            1. **Step 1 — Reserve Inventory**: Checks stock and reserves units
            2. **Step 2 — Process Payment**: Charges the customer
            3. **Step 3 — Schedule Shipping**: Books carrier and generates tracking number
            
            **Failure Scenarios (set `failureScenario` field):**
            - `NONE` → All steps succeed (Happy Path)
            - `INVENTORY_FAILURE` → Step 1 fails, no compensation needed
            - `PAYMENT_FAILURE` → Step 2 fails → compensates Step 1 (inventory released)
            - `SHIPPING_FAILURE` → Step 3 fails → compensates Step 2 (refund) + Step 1 (inventory released)
            
            **Available Products:** PROD-001 (Laptop), PROD-002 (Mouse), PROD-003 (Keyboard), PROD-004 (Monitor), PROD-005 (Headphones)
            """
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Order created and all saga steps completed successfully"),
        @ApiResponse(responseCode = "422", description = "Saga failed — compensation has been executed",
            content = @Content(schema = @Schema(implementation = com.saga.pattern.common.exception.GlobalExceptionHandler.ErrorResponse.class))),
        @ApiResponse(responseCode = "400", description = "Invalid request payload"),
        @ApiResponse(responseCode = "404", description = "Product not found in inventory")
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        content = @Content(
            examples = {
                @ExampleObject(name = "Happy Path", value = """
                    {
                      "customerId": "CUST-001",
                      "productId": "PROD-001",
                      "quantity": 2,
                      "deliveryAddress": "123 Main St, New York, NY 10001",
                      "failureScenario": "NONE"
                    }"""),
                @ExampleObject(name = "Inventory Failure", value = """
                    {
                      "customerId": "CUST-002",
                      "productId": "PROD-002",
                      "quantity": 1,
                      "deliveryAddress": "456 Oak Ave, Chicago, IL 60601",
                      "failureScenario": "INVENTORY_FAILURE"
                    }"""),
                @ExampleObject(name = "Payment Failure (Compensation: Release Inventory)", value = """
                    {
                      "customerId": "CUST-003",
                      "productId": "PROD-003",
                      "quantity": 1,
                      "deliveryAddress": "789 Pine Rd, Austin, TX 73301",
                      "failureScenario": "PAYMENT_FAILURE"
                    }"""),
                @ExampleObject(name = "Shipping Failure (Full Compensation: Refund + Release Inventory)", value = """
                    {
                      "customerId": "CUST-001",
                      "productId": "PROD-004",
                      "quantity": 1,
                      "deliveryAddress": "999 Sunset Blvd, Los Angeles, CA 90028",
                      "failureScenario": "SHIPPING_FAILURE"
                    }""")
            }
        )
    )
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        OrderResponse response = orchestrator.startOrderSaga(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(
        summary = "List All Orders",
        description = "Returns all orders with their current status. " +
                      "Use the status query parameter to filter by OrderStatus."
    )
    public ResponseEntity<List<OrderResponse>> getAllOrders(
            @Parameter(description = "Filter by order status")
            @RequestParam(required = false) OrderStatus status) {

        List<OrderResponse> orders;
        if (status != null) {
            orders = orderService.findByStatus(status).stream()
                    .map(OrderResponse::from).collect(Collectors.toList());
        } else {
            orders = orderService.findAll().stream()
                    .map(OrderResponse::from).collect(Collectors.toList());
        }
        return ResponseEntity.ok(orders);
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Get Order by ID", description = "Returns a single order with its current saga status")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Order found"),
        @ApiResponse(responseCode = "404", description = "Order not found")
    })
    public ResponseEntity<OrderResponse> getOrderById(
            @Parameter(description = "Order ID", example = "1")
            @PathVariable Long orderId) {
        return ResponseEntity.ok(OrderResponse.from(orderService.findById(orderId)));
    }

    @GetMapping("/customer/{customerId}")
    @Operation(summary = "Get Orders by Customer", description = "Returns all orders for a specific customer")
    public ResponseEntity<List<OrderResponse>> getOrdersByCustomer(
            @Parameter(description = "Customer ID", example = "CUST-001")
            @PathVariable String customerId) {
        return ResponseEntity.ok(
                orderService.findByCustomer(customerId).stream()
                        .map(OrderResponse::from).collect(Collectors.toList()));
    }

    @PostMapping("/{orderId}/cancel")
    @Operation(
        summary = "Cancel Order",
        description = "Cancels a PENDING or FAILED order. Cannot cancel COMPLETED orders."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Order cancelled successfully"),
        @ApiResponse(responseCode = "400", description = "Order cannot be cancelled in its current state"),
        @ApiResponse(responseCode = "404", description = "Order not found")
    })
    public ResponseEntity<OrderResponse> cancelOrder(
            @Parameter(description = "Order ID", example = "1")
            @PathVariable Long orderId) {
        return ResponseEntity.ok(OrderResponse.from(orderService.cancelOrder(orderId)));
    }
}
