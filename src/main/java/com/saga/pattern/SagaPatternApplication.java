package com.saga.pattern;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot Saga Pattern Demonstration
 *
 * <p>This application showcases the <strong>Orchestration-based Saga Pattern</strong>,
 * an industry-standard approach to managing distributed transactions across
 * multiple services without using distributed ACID transactions (2PC).
 *
 * <p><strong>What is the Saga Pattern?</strong><br>
 * A Saga is a sequence of local transactions where each transaction updates
 * a single service and publishes an event or message to trigger the next step.
 * If any step fails, compensating transactions are executed in reverse order
 * to undo the changes made by previous steps, maintaining data consistency.
 *
 * <p><strong>Orchestration vs Choreography:</strong>
 * <ul>
 *   <li><strong>Orchestration (this demo)</strong>: A central orchestrator tells
 *       each participant service what to do. Clear control flow, easier to debug.</li>
 *   <li><strong>Choreography</strong>: Services react to events independently.
 *       Decoupled but harder to trace.</li>
 * </ul>
 *
 * <p><strong>Use Cases:</strong>
 * <ul>
 *   <li>E-commerce order processing (Order → Inventory → Payment → Shipping)</li>
 *   <li>Financial transfers across multiple accounts</li>
 *   <li>Travel booking (flight + hotel + car rental)</li>
 *   <li>Any multi-step business process requiring eventual consistency</li>
 * </ul>
 *
 * <p><strong>Access:</strong>
 * <ul>
 *   <li>Swagger UI: <a href="http://localhost:8080/swagger-ui.html">http://localhost:8080/swagger-ui.html</a></li>
 *   <li>H2 Console: <a href="http://localhost:8080/h2-console">http://localhost:8080/h2-console</a></li>
 * </ul>
 */
@SpringBootApplication
public class SagaPatternApplication {

    public static void main(String[] args) {
        SpringApplication.run(SagaPatternApplication.class, args);
    }
}
