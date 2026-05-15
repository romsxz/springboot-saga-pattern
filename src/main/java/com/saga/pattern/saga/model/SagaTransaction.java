package com.saga.pattern.saga.model;

import com.saga.pattern.common.enums.SagaStatus;
import com.saga.pattern.common.enums.SagaStepStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Tracks the overall state of a Saga distributed transaction.
 *
 * <p>This entity is the "brain" of the orchestration pattern. It provides:
 * <ul>
 *   <li>Full audit trail of every saga execution</li>
 *   <li>Current step visibility for monitoring dashboards</li>
 *   <li>Compensation state tracking for debugging failures</li>
 *   <li>Correlation between order, payment, inventory, and shipping records</li>
 * </ul>
 *
 * <p>In a production system, this data feeds into APM tools (Datadog, New Relic)
 * and provides the foundation for distributed tracing (Jaeger, Zipkin).
 */
@Entity
@Table(name = "saga_transactions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SagaTransaction {

    @Id
    @Column(nullable = false, unique = true)
    private String sagaId;

    @Column(nullable = false)
    private Long orderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private SagaStatus status = SagaStatus.STARTED;

    /**
     * Name of the step currently executing or last executed.
     */
    @Column
    private String currentStep;

    /**
     * Name of the step that failed, triggering compensation.
     */
    @Column
    private String failedStep;

    /**
     * Human-readable description of the failure.
     */
    @Column(length = 1000)
    private String failureReason;

    /**
     * Total number of compensation transactions executed.
     */
    @Column
    @Builder.Default
    private Integer compensationCount = 0;

    @OneToMany(mappedBy = "sagaId", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private List<SagaStepLog> stepLogs = new ArrayList<>();

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime startedAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @Column
    private LocalDateTime completedAt;

    // ──────────────────────────────────────────────
    // Helper methods
    // ──────────────────────────────────────────────

    public void addStepLog(SagaStepLog log) {
        stepLogs.add(log);
    }

    public void markCompleted() {
        this.status = SagaStatus.COMPLETED;
        this.completedAt = LocalDateTime.now();
    }

    public void markCompensated(String failedStep, String reason) {
        this.status = SagaStatus.COMPENSATED;
        this.failedStep = failedStep;
        this.failureReason = reason;
        this.completedAt = LocalDateTime.now();
    }

    public void markCompensationFailed(String reason) {
        this.status = SagaStatus.COMPENSATION_FAILED;
        this.failureReason = reason;
        this.completedAt = LocalDateTime.now();
    }
}
