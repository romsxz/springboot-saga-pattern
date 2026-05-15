package com.saga.pattern.saga.model;

import com.saga.pattern.common.enums.SagaStepStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Records the execution history of each individual step within a Saga.
 *
 * <p>This provides granular, step-level audit logging that is essential for:
 * <ul>
 *   <li>Post-mortem analysis of failed transactions</li>
 *   <li>Compliance and regulatory audit trails</li>
 *   <li>Distributed tracing integration</li>
 *   <li>Identifying slow steps for performance optimization</li>
 * </ul>
 */
@Entity
@Table(name = "saga_step_logs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SagaStepLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String sagaId;

    @Column(nullable = false)
    private String stepName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SagaStepStatus stepStatus;

    /**
     * Additional context about the step execution (e.g., payment ID, shipment ID).
     */
    @Column(length = 500)
    private String details;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime executedAt;
}
