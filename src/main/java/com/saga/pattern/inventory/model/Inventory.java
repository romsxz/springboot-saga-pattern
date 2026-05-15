package com.saga.pattern.inventory.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Represents a product in the inventory system.
 *
 * <p>During saga execution:
 * <ul>
 *   <li><strong>Execute</strong>: {@code availableQuantity -= requested},
 *       {@code reservedQuantity += requested}</li>
 *   <li><strong>Compensate</strong>: {@code availableQuantity += requested},
 *       {@code reservedQuantity -= requested}</li>
 * </ul>
 *
 * <p>Separating {@code availableQuantity} from {@code reservedQuantity} ensures
 * we don't oversell products while a saga is still in flight.
 */
@Entity
@Table(name = "inventory")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Inventory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String productId;

    @Column(nullable = false)
    private String productName;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    /**
     * Units physically available and not yet reserved by any pending saga.
     */
    @Column(nullable = false)
    @Builder.Default
    private Integer availableQuantity = 0;

    /**
     * Units reserved by in-flight sagas; not yet confirmed as sold.
     */
    @Column(nullable = false)
    @Builder.Default
    private Integer reservedQuantity = 0;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
