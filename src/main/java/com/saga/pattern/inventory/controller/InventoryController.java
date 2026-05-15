package com.saga.pattern.inventory.controller;

import com.saga.pattern.inventory.model.Inventory;
import com.saga.pattern.inventory.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for viewing and managing inventory.
 *
 * <p>Demonstrates how the Saga pattern modifies inventory state:
 * reserved quantities change during saga execution, and are
 * released on compensation or confirmed on completion.
 */
@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
@Tag(
    name = "Inventory Management",
    description = "View product stock levels. Notice how availableQuantity and reservedQuantity " +
                  "change as saga steps execute and compensate."
)
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping
    @Operation(
        summary = "List All Products",
        description = "Returns all products with current stock levels. " +
                      "After a successful saga, reservedQuantity decreases and availableQuantity is updated."
    )
    public ResponseEntity<List<Inventory>> getAllInventory() {
        return ResponseEntity.ok(inventoryService.findAll());
    }

    @GetMapping("/{productId}")
    @Operation(summary = "Get Product by ID", description = "Returns stock details for a specific product")
    public ResponseEntity<Inventory> getInventoryByProductId(
            @Parameter(description = "Product ID", example = "PROD-001")
            @PathVariable String productId) {
        return ResponseEntity.ok(inventoryService.findByProductId(productId));
    }

    @GetMapping("/low-stock")
    @Operation(
        summary = "Get Low Stock Items",
        description = "Returns products with available quantity at or below the given threshold (default: 5)"
    )
    public ResponseEntity<List<Inventory>> getLowStockItems(
            @Parameter(description = "Stock threshold", example = "10")
            @RequestParam(defaultValue = "5") int threshold) {
        return ResponseEntity.ok(inventoryService.findLowStockItems(threshold));
    }

    @PutMapping("/{productId}/restock")
    @Operation(
        summary = "Restock Product",
        description = "Adds units to a product's available quantity. Useful for resetting demo state."
    )
    public ResponseEntity<Inventory> restockProduct(
            @Parameter(description = "Product ID", example = "PROD-001")
            @PathVariable String productId,
            @Parameter(description = "Units to add", example = "50")
            @RequestParam int quantity) {
        return ResponseEntity.ok(inventoryService.updateStock(productId, quantity));
    }
}
