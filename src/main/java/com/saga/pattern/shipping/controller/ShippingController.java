package com.saga.pattern.shipping.controller;

import com.saga.pattern.shipping.model.Shipment;
import com.saga.pattern.shipping.service.ShippingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/shipments")
@RequiredArgsConstructor
@Tag(
    name = "Shipment Records",
    description = "View shipment records created by the saga. After SHIPPING_FAILURE, " +
                  "observe shipment status change to CANCELLED during compensation."
)
public class ShippingController {

    private final ShippingService shippingService;

    @GetMapping
    @Operation(
        summary = "List All Shipments",
        description = "Returns all shipment records. Check status: SCHEDULED (active) or CANCELLED (compensated)."
    )
    public ResponseEntity<List<Shipment>> getAllShipments() {
        return ResponseEntity.ok(shippingService.findAll());
    }

    @GetMapping("/order/{orderId}")
    @Operation(summary = "Get Shipment by Order ID", description = "Returns the shipment record for a specific order")
    public ResponseEntity<Shipment> getShipmentByOrderId(
            @Parameter(description = "Order ID", example = "1")
            @PathVariable Long orderId) {
        return ResponseEntity.ok(shippingService.findByOrderId(orderId));
    }
}
