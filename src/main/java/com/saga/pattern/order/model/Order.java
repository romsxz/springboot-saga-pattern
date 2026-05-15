package com.saga.pattern.order.model;

import com.saga.pattern.common.enums.FailureScenario;
import com.saga.pattern.common.enums.OrderStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Represents a customer order within the Saga orchestration.
 *
 * <p>This is the central aggregate that the saga tracks through its lifecycle.
 * The {@code status} field reflects which saga step has completed, providing
 * real-time visibility into the distributed transaction's progress.
 *
 * <p>The {@code failureScenario} field is used for demonstration purposes only —
 * in production this would be driven by actual business logic and external services.
 */
@Entity
@Table(name = "orders")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String customerId;

    @Column(nullable = false)
    private String productId;

    @Column(nullable = false)
    private String productName;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false)
    private String deliveryAddress;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private OrderStatus status = OrderStatus.PENDING;

    /**
     * References the Saga transaction managing this order's distributed steps.
     * Populated after the saga is initiated.
     */
    @Column
    private String sagaId;

    /**
     * Failure scenario for demonstration purposes.
     * Determines which step will be forced to fail for educational testing.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private FailureScenario failureScenario = FailureScenario.NONE;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
