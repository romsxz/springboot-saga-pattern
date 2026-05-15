package com.saga.pattern.shipping.model;

import com.saga.pattern.common.enums.ShipmentStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Represents a shipment scheduled for a fulfilled order.
 *
 * <p>In the saga flow:
 * <ul>
 *   <li><strong>Execute</strong>: Schedule a shipment with the carrier; SCHEDULED status</li>
 *   <li><strong>Compensate</strong>: Cancel the shipment; CANCELLED status</li>
 * </ul>
 *
 * <p>Shipping is the final step in the saga. If it fails, both payment
 * (refund) and inventory (release reservation) must be compensated.
 */
@Entity
@Table(name = "shipments")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Shipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long orderId;

    @Column(nullable = false)
    private String customerId;

    @Column(nullable = false)
    private String deliveryAddress;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ShipmentStatus status = ShipmentStatus.SCHEDULED;

    /**
     * Carrier tracking number (simulated).
     */
    @Column
    private String trackingNumber;

    /**
     * Name of the shipping carrier used.
     */
    @Column
    @Builder.Default
    private String carrier = "FEDEX";

    /**
     * Reference to the saga transaction that created this shipment.
     */
    @Column
    private String sagaId;

    /**
     * Reason for failure or cancellation.
     */
    @Column
    private String notes;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
