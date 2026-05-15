package com.saga.pattern.saga.controller;

import com.saga.pattern.common.enums.SagaStatus;
import com.saga.pattern.common.exception.ResourceNotFoundException;
import com.saga.pattern.saga.model.SagaTransaction;
import com.saga.pattern.saga.repository.SagaTransactionRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for monitoring saga transaction state and audit logs.
 *
 * <p>This is the observability interface — it provides complete visibility
 * into the distributed transaction lifecycle, including all step logs.
 * In production, this data feeds dashboards and alerting systems.
 */
@RestController
@RequestMapping("/api/saga-transactions")
@RequiredArgsConstructor
@Tag(
    name = "Saga Transaction Monitor",
    description = "Inspect the state of saga transactions and their step-by-step audit logs. " +
                  "This is the observability layer of the orchestration pattern — showing exactly " +
                  "what happened, when, and why during each distributed transaction."
)
public class SagaTransactionController {

    private final SagaTransactionRepository sagaTransactionRepository;

    @GetMapping
    @Operation(
        summary = "List All Saga Transactions",
        description = "Returns all saga transaction records with step logs. " +
                      "Use this to observe the full history of every order's distributed transaction."
    )
    public ResponseEntity<List<SagaTransaction>> getAllSagaTransactions(
            @Parameter(description = "Filter by saga status")
            @RequestParam(required = false) SagaStatus status) {

        if (status != null) {
            return ResponseEntity.ok(sagaTransactionRepository.findByStatus(status));
        }
        return ResponseEntity.ok(sagaTransactionRepository.findAll());
    }

    @GetMapping("/{sagaId}")
    @Operation(
        summary = "Get Saga Transaction by ID",
        description = "Returns a complete saga transaction record including all step execution logs."
    )
    public ResponseEntity<SagaTransaction> getSagaTransactionById(
            @Parameter(description = "Saga transaction ID", example = "SAGA-ABC123456789")
            @PathVariable String sagaId) {
        return ResponseEntity.ok(
                sagaTransactionRepository.findById(sagaId)
                        .orElseThrow(() -> new ResourceNotFoundException("Saga transaction", sagaId)));
    }

    @GetMapping("/order/{orderId}")
    @Operation(
        summary = "Get Saga Transaction by Order ID",
        description = "Looks up the saga transaction associated with a specific order."
    )
    public ResponseEntity<SagaTransaction> getSagaTransactionByOrderId(
            @Parameter(description = "Order ID", example = "1")
            @PathVariable Long orderId) {
        return ResponseEntity.ok(
                sagaTransactionRepository.findByOrderId(orderId)
                        .orElseThrow(() -> new ResourceNotFoundException("Saga transaction for order", orderId)));
    }
}
