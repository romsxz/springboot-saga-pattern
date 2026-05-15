package com.saga.pattern.payment.model;

import com.saga.pattern.common.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Represents a payment transaction linked to an order.
 *
 * <p>In the saga flow:
 * <ul>
 *   <li><strong>Execute</strong>: Charge the customer; set status to COMPLETED</li>
 *   <li><strong>Compensate</strong>: Refund the customer; set status to REFUNDED</li>
 * </ul>
 *
 * <p>Each payment record is immutable after creation — refunds create a new
 * payment entry with REFUNDED status, maintaining a full audit trail.
 */
@Entity
@Table(name = "payments")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long orderId;

    @Column(nullable = false)
    private String customerId;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    /**
     * Payment method used (e.g., CREDIT_CARD, DEBIT_CARD, WALLET).
     */
    @Column(nullable = false)
    @Builder.Default
    private String paymentMethod = "CREDIT_CARD";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private PaymentStatus status = PaymentStatus.PENDING;

    /**
     * Reference to the saga transaction managing this payment.
     */
    @Column
    private String sagaId;

    /**
     * Transaction ID from the payment gateway (simulated).
     */
    @Column
    private String transactionReference;

    /**
     * Reason for failure, populated when status is FAILED.
     */
    @Column
    private String failureReason;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
