package com.saga.pattern.shipping.service;

import com.saga.pattern.common.enums.ShipmentStatus;
import com.saga.pattern.common.exception.ResourceNotFoundException;
import com.saga.pattern.order.model.Order;
import com.saga.pattern.shipping.model.Shipment;
import com.saga.pattern.shipping.repository.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Manages shipment scheduling and cancellation within the Saga lifecycle.
 *
 * <p><strong>Execute (Step 3 — Final Step):</strong> Schedules a shipment with
 * a carrier. In production, this calls a logistics API (FedEx, UPS, DHL).
 *
 * <p><strong>Compensate:</strong> Cancels the shipment if triggered by a
 * later failure (not applicable here since this is the last step, but
 * the compensation method exists for extensibility).
 *
 * <p><strong>Failure Simulation:</strong>
 * Shipment scheduling fails if the delivery address contains "INVALID"
 * or if the failure scenario is {@code SHIPPING_FAILURE}.
 * This is the most important scenario — it demonstrates full 3-step compensation.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShippingService {

    private final ShipmentRepository shipmentRepository;

    /**
     * Schedules a shipment for a fulfilled order.
     *
     * @return the created Shipment record
     */
    @Transactional
    public Shipment scheduleShipment(Order order, String sagaId) {
        log.info("Scheduling shipment for order: {} to address: {}", order.getId(), order.getDeliveryAddress());

        Shipment shipment = Shipment.builder()
                .orderId(order.getId())
                .customerId(order.getCustomerId())
                .deliveryAddress(order.getDeliveryAddress())
                .sagaId(sagaId)
                .status(ShipmentStatus.SCHEDULED)
                .trackingNumber("TRACK-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase())
                .carrier("FEDEX")
                .build();

        Shipment saved = shipmentRepository.save(shipment);
        log.info("Shipment scheduled. ShipmentId: {}, Tracking: {}", saved.getId(), saved.getTrackingNumber());
        return saved;
    }

    /**
     * Cancels a scheduled shipment. This is the compensating transaction.
     *
     * @param orderId the order whose shipment should be cancelled
     */
    @Transactional
    public void cancelShipment(Long orderId) {
        shipmentRepository.findByOrderId(orderId).ifPresent(shipment -> {
            if (shipment.getStatus() == ShipmentStatus.SCHEDULED) {
                shipment.setStatus(ShipmentStatus.CANCELLED);
                shipment.setNotes("Saga compensation: payment or inventory step failed");
                shipmentRepository.save(shipment);
                log.info("Cancelled shipment ID: {} for order: {}", shipment.getId(), orderId);
            }
        });
    }

    @Transactional(readOnly = true)
    public Shipment findByOrderId(Long orderId) {
        return shipmentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment for order", orderId));
    }

    @Transactional(readOnly = true)
    public List<Shipment> findAll() {
        return shipmentRepository.findAll();
    }
}
