package com.saga.pattern.payment.controller;

import com.saga.pattern.payment.model.Payment;
import com.saga.pattern.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for viewing payment transaction records.
 */
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Tag(
    name = "Payment Records",
    description = "View payment and refund records. After PAYMENT_FAILURE or SHIPPING_FAILURE scenarios, " +
                  "observe how payment status changes (COMPLETED → REFUNDED) during compensation."
)
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping
    @Operation(
        summary = "List All Payments",
        description = "Returns all payment records. Check status field to see COMPLETED or REFUNDED transactions."
    )
    public ResponseEntity<List<Payment>> getAllPayments() {
        return ResponseEntity.ok(paymentService.findAll());
    }

    @GetMapping("/order/{orderId}")
    @Operation(summary = "Get Payment by Order ID", description = "Returns the payment record for a specific order")
    public ResponseEntity<Payment> getPaymentByOrderId(
            @Parameter(description = "Order ID", example = "1")
            @PathVariable Long orderId) {
        return ResponseEntity.ok(paymentService.findByOrderId(orderId));
    }

    @GetMapping("/customer/{customerId}")
    @Operation(summary = "Get Payments by Customer", description = "Returns all payment records for a customer")
    public ResponseEntity<List<Payment>> getPaymentsByCustomer(
            @Parameter(description = "Customer ID", example = "CUST-001")
            @PathVariable String customerId) {
        return ResponseEntity.ok(paymentService.findByCustomer(customerId));
    }
}
