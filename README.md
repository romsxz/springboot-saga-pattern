# Spring Boot Saga Pattern — Orchestration-Based Distributed Transactions

> A production-quality demonstration of the **Saga Pattern** for managing distributed transactions in microservices architectures, built with Spring Boot 3.4 and industry best practices.

---

## Table of Contents

1. [Project Overview](#project-overview)
2. [What is the Saga Pattern?](#what-is-the-saga-pattern)
3. [When to Use the Saga Pattern](#when-to-use-the-saga-pattern)
4. [Technology Stack](#technology-stack)
5. [Project Structure](#project-structure)
6. [Getting Started](#getting-started)
7. [API Workflow](#api-workflow)
8. [Test Scenarios](#test-scenarios)
9. [Advantages & Industry Best Practices Applied](#advantages--industry-best-practices-applied)
10. [Scaling to Production](#scaling-to-production)

---

## Project Overview

This project models an **e-commerce order processing system** to demonstrate the Saga Pattern. When a customer places an order, three distributed operations must succeed as a unit:

| Step | Service | Action | Compensation (if a later step fails) |
|------|---------|--------|--------------------------------------|
| 1 | Inventory Service | Reserve stock | Release reservation |
| 2 | Payment Service | Charge customer | Refund payment |
| 3 | Shipping Service | Schedule delivery | Cancel shipment |

If **any step fails**, the orchestrator automatically executes compensating transactions **in reverse order** to restore data consistency across all services — without any distributed locks or 2-Phase Commit (2PC).

---

## What is the Saga Pattern?

A **Saga** is a design pattern for managing distributed transactions in a microservices architecture. Instead of using a single ACID transaction spanning multiple services (which requires costly distributed locking), a Saga breaks the transaction into a sequence of **local transactions**, each within a single service.

### The Problem It Solves

In a monolith, a single database transaction guarantees atomicity:
```sql
BEGIN TRANSACTION;
  UPDATE inventory SET qty = qty - 2 WHERE product_id = 'P1';
  INSERT INTO payments (amount) VALUES (299.99);
  INSERT INTO shipments (address) VALUES ('123 Main St');
COMMIT; -- or ROLLBACK if anything fails
```

In microservices, each service has its own database. You **cannot** use a single transaction across service boundaries. This is known as the **distributed transaction problem**.

### The Saga Solution

A Saga replaces the distributed transaction with a sequence of local transactions + compensating transactions:

```
Order Created (PENDING)
    │
    ▼
[Step 1] Reserve Inventory ──► SUCCESS
    │                                │
    ▼ FAIL                           ▼
No compensation needed        [Step 2] Process Payment ──► SUCCESS
(nothing was done yet)               │                           │
                                     ▼ FAIL                      ▼
                               Compensate Step 1          [Step 3] Schedule Shipping ──► SUCCESS
                               (release inventory)               │                           │
                                                                 ▼ FAIL                      ▼
                                                           Compensate Step 2           Order COMPLETED ✓
                                                           (refund payment)
                                                           Compensate Step 1
                                                           (release inventory)
                                                               │
                                                               ▼
                                                          Order FAILED
                                                      (system back to consistent state)
```

### Orchestration vs Choreography

There are two implementation styles:

| | **Orchestration** (this project) | **Choreography** |
|--|----------------------------------|-----------------|
| **How it works** | A central coordinator tells each service what to do | Services react to events independently |
| **Control flow** | Explicit, sequential, centralized | Implicit, event-driven, decentralized |
| **Visibility** | Easy to trace and debug | Harder to track across services |
| **Error handling** | Centralized in the orchestrator | Distributed across services |
| **Best for** | Complex flows with many steps | Simple, loosely coupled flows |
| **Example** | This project's `OrderSagaOrchestrator` | Apache Kafka event chains |

---

## When to Use the Saga Pattern

### ✅ Use it when:
- You have **multiple microservices** that must participate in a single business transaction
- You need **eventual consistency** (not strong consistency) across services
- You cannot or should not use **2-Phase Commit (2PC)** due to performance or availability concerns
- Your operations can be **logically reversed** (compensated)
- You need a full **audit trail** of distributed operations

### ❌ Don't use it when:
- You have a **single service with one database** — just use a regular transaction
- Your operations are **truly irreversible** (e.g., sending SMS, detonating explosives) — use careful design
- You require **strong consistency** (e.g., financial transfers where even temporary inconsistency is unacceptable) — consider 2PC or event sourcing

### Real-World Use Cases:
- **E-commerce**: Order → Inventory → Payment → Shipping (this project)
- **Banking**: Transfer → Debit Account A → Credit Account B → Notify
- **Travel Booking**: Book Flight → Book Hotel → Book Car Rental
- **Insurance Claims**: File Claim → Verify Coverage → Calculate Payout → Issue Payment

---

## Technology Stack

| Technology | Version | Purpose |
|------------|---------|---------|
| **Spring Boot** | 3.4.0 | Application framework |
| **Spring Data JPA / Hibernate** | 6.x | ORM and database access |
| **H2 Database** | Runtime | In-memory database for demo |
| **Lombok** | Latest | Boilerplate reduction |
| **SpringDoc OpenAPI** | 2.7.0 | Swagger UI for API testing |
| **JUnit 5** | 5.x | Testing framework |
| **Mockito** | 5.x | Mocking framework |
| **Maven** | 3.x | Build tool |
| **Java** | 17 | Language version (LTS) |

---

## Project Structure

```
springboot-saga-pattern/
├── pom.xml
├── .gitignore
├── README.md
└── src/
    ├── main/
    │   ├── java/com/saga/pattern/
    │   │   ├── SagaPatternApplication.java        # Entry point with full documentation
    │   │   ├── config/
    │   │   │   ├── SwaggerConfig.java             # OpenAPI / Swagger UI configuration
    │   │   │   └── DataInitializer.java           # Seeds 5 products on startup
    │   │   ├── common/
    │   │   │   ├── enums/
    │   │   │   │   ├── OrderStatus.java           # Order lifecycle states
    │   │   │   │   ├── PaymentStatus.java         # Payment lifecycle states
    │   │   │   │   ├── SagaStatus.java            # Saga transaction states
    │   │   │   │   ├── SagaStepStatus.java        # Individual step states
    │   │   │   │   ├── ShipmentStatus.java        # Shipment lifecycle states
    │   │   │   │   └── FailureScenario.java       # Demo failure injection enum
    │   │   │   └── exception/
    │   │   │       ├── SagaException.java         # Saga-specific exception
    │   │   │       ├── ResourceNotFoundException.java
    │   │   │       └── GlobalExceptionHandler.java # Centralized error responses
    │   │   ├── saga/                              # ⭐ CORE SAGA PATTERN
    │   │   │   ├── step/
    │   │   │   │   ├── SagaStep.java              # Contract: execute() + compensate()
    │   │   │   │   ├── ReserveInventoryStep.java  # Step 1 with compensation
    │   │   │   │   ├── ProcessPaymentStep.java    # Step 2 with compensation
    │   │   │   │   └── ScheduleShippingStep.java  # Step 3 with compensation
    │   │   │   ├── orchestrator/
    │   │   │   │   └── OrderSagaOrchestrator.java # Central coordinator
    │   │   │   ├── model/
    │   │   │   │   ├── SagaTransaction.java       # Saga state tracking entity
    │   │   │   │   └── SagaStepLog.java           # Per-step audit log entity
    │   │   │   ├── repository/
    │   │   │   │   ├── SagaTransactionRepository.java
    │   │   │   │   └── SagaStepLogRepository.java
    │   │   │   └── controller/
    │   │   │       └── SagaTransactionController.java
    │   │   ├── order/
    │   │   │   ├── model/Order.java
    │   │   │   ├── repository/OrderRepository.java
    │   │   │   ├── service/OrderService.java
    │   │   │   ├── controller/OrderController.java
    │   │   │   └── dto/
    │   │   │       ├── CreateOrderRequest.java
    │   │   │       └── OrderResponse.java
    │   │   ├── inventory/
    │   │   │   ├── model/Inventory.java
    │   │   │   ├── repository/InventoryRepository.java
    │   │   │   ├── service/InventoryService.java
    │   │   │   └── controller/InventoryController.java
    │   │   ├── payment/
    │   │   │   ├── model/Payment.java
    │   │   │   ├── repository/PaymentRepository.java
    │   │   │   ├── service/PaymentService.java
    │   │   │   └── controller/PaymentController.java
    │   │   └── shipping/
    │   │       ├── model/Shipment.java
    │   │       ├── repository/ShipmentRepository.java
    │   │       ├── service/ShippingService.java
    │   │       └── controller/ShippingController.java
    │   └── resources/
    │       └── application.yml
    └── test/
        └── java/com/saga/pattern/
            ├── saga/
            │   ├── OrderSagaOrchestratorTest.java # 5 orchestrator tests
            │   ├── ReserveInventoryStepTest.java  # 5 step tests
            │   ├── ProcessPaymentStepTest.java    # 5 step tests
            │   └── ScheduleShippingStepTest.java  # 5 step tests
            ├── order/
            │   └── OrderServiceTest.java          # 7 service tests
            ├── inventory/
            │   └── InventoryServiceTest.java      # 6 service tests
            └── payment/
                └── PaymentServiceTest.java        # 5 service tests
```

---

## Getting Started

### Prerequisites
- Java 17+
- Maven 3.6+

### Run the Application

```bash
# Clone or navigate to the project
cd springboot-saga-pattern

# Build and run
mvn spring-boot:run

# Or build a JAR first
mvn clean package
java -jar target/springboot-saga-pattern-1.0.0.jar
```

### Access the Application

| URL | Description |
|-----|-------------|
| http://localhost:8080/swagger-ui.html | **Swagger UI** — Interactive API testing |
| http://localhost:8080/api-docs | OpenAPI JSON spec |
| http://localhost:8080/h2-console | H2 Database console (JDBC URL: `jdbc:h2:mem:sagadb`) |

### Run Unit Tests

```bash
mvn test
```

All **33 unit tests** should pass.

---

## API Workflow

### Endpoints Summary

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/orders` | **⭐ Create Order + Trigger Saga** |
| `GET` | `/api/orders` | List all orders (with optional `?status=` filter) |
| `GET` | `/api/orders/{id}` | Get order by ID |
| `GET` | `/api/orders/customer/{customerId}` | Get orders by customer |
| `POST` | `/api/orders/{id}/cancel` | Cancel a PENDING/FAILED order |
| `GET` | `/api/inventory` | List all products with stock levels |
| `GET` | `/api/inventory/{productId}` | Get product stock detail |
| `GET` | `/api/inventory/low-stock?threshold=5` | Find low-stock items |
| `PUT` | `/api/inventory/{productId}/restock?quantity=50` | Restock a product |
| `GET` | `/api/payments` | List all payment records |
| `GET` | `/api/payments/order/{orderId}` | Get payment for an order |
| `GET` | `/api/payments/customer/{customerId}` | Get payments by customer |
| `GET` | `/api/shipments` | List all shipment records |
| `GET` | `/api/shipments/order/{orderId}` | Get shipment for an order |
| `GET` | `/api/saga-transactions` | **⭐ List all saga audit logs** |
| `GET` | `/api/saga-transactions/{sagaId}` | Get saga transaction by ID |
| `GET` | `/api/saga-transactions/order/{orderId}` | Get saga for an order |

### Seeded Products

On startup, 5 products are automatically loaded:

| Product ID | Name | Price | Stock |
|------------|------|-------|-------|
| `PROD-001` | MacBook Pro 16" | $2,499.99 | 50 |
| `PROD-002` | Apple Magic Mouse | $79.99 | 200 |
| `PROD-003` | Mechanical Keyboard | $149.99 | 75 |
| `PROD-004` | 4K Ultra-Wide Monitor | $899.99 | 30 |
| `PROD-005` | Sony WH-1000XM5 Headphones | $349.99 | 100 |

---

## Test Scenarios

### Scenario 1: Happy Path (NONE) ✅

All 3 saga steps succeed. Order reaches COMPLETED status.

**Request:**
```json
POST /api/orders
{
  "customerId": "CUST-001",
  "productId": "PROD-001",
  "quantity": 2,
  "deliveryAddress": "123 Main St, New York, NY 10001",
  "failureScenario": "NONE"
}
```

**What to observe:**
- Response: HTTP 201, `status: "COMPLETED"`
- `GET /api/inventory/PROD-001` → `availableQuantity` decreased by 2, `reservedQuantity` is 0 (sale confirmed)
- `GET /api/payments` → one record with `status: "COMPLETED"`
- `GET /api/shipments` → one record with `status: "SCHEDULED"` and a tracking number
- `GET /api/saga-transactions` → saga with `status: "COMPLETED"` and 3 step logs

---

### Scenario 2: Inventory Failure — Step 1 Fails (No Compensation Needed) ❌

```json
{
  "customerId": "CUST-002",
  "productId": "PROD-002",
  "quantity": 1,
  "deliveryAddress": "456 Oak Ave, Chicago, IL 60601",
  "failureScenario": "INVENTORY_FAILURE"
}
```

**What to observe:**
- Response: HTTP 422, `failedStep: "RESERVE_INVENTORY"`
- `GET /api/inventory/PROD-002` → stock unchanged (nothing was reserved)
- `GET /api/payments` → no new payment (Step 2 never ran)
- `GET /api/shipments` → no new shipment (Step 3 never ran)
- `GET /api/saga-transactions` → saga with `status: "COMPENSATED"`, `compensationCount: 0`

---

### Scenario 3: Payment Failure — Step 2 Fails → Inventory Compensation 🔄

```json
{
  "customerId": "CUST-003",
  "productId": "PROD-003",
  "quantity": 1,
  "deliveryAddress": "789 Pine Rd, Austin, TX 73301",
  "failureScenario": "PAYMENT_FAILURE"
}
```

**Compensation sequence:**
1. Step 2 fails → trigger compensation
2. Step 1 compensates: inventory reservation released

**What to observe:**
- Response: HTTP 422, `failedStep: "PROCESS_PAYMENT"`
- `GET /api/inventory/PROD-003` → `availableQuantity` restored (reservation released)
- `GET /api/payments` → no completed payment
- `GET /api/saga-transactions` → saga `status: "COMPENSATED"`, `compensationCount: 1`

---

### Scenario 4: Shipping Failure — Full Compensation 🔄🔄🔄

This is the **most illustrative scenario** — all 3 services are affected.

```json
{
  "customerId": "CUST-001",
  "productId": "PROD-004",
  "quantity": 1,
  "deliveryAddress": "999 Sunset Blvd, Los Angeles, CA 90028",
  "failureScenario": "SHIPPING_FAILURE"
}
```

**Compensation sequence (LIFO order):**
1. Step 3 fails → trigger compensation
2. Step 2 compensates: payment **refunded**
3. Step 1 compensates: inventory reservation **released**

**What to observe:**
- Response: HTTP 422, `failedStep: "SCHEDULE_SHIPPING"`
- `GET /api/inventory/PROD-004` → `availableQuantity` restored
- `GET /api/payments` → payment record with `status: "REFUNDED"`
- `GET /api/shipments` → no shipment (step failed before creation)
- `GET /api/saga-transactions` → saga `status: "COMPENSATED"`, `compensationCount: 2`

---

## Advantages & Industry Best Practices Applied

### 1. No Distributed Locks
Unlike 2-Phase Commit (2PC), the Saga Pattern doesn't hold locks across services. Each service's local transaction commits immediately, dramatically improving throughput and availability.

### 2. Failure Isolation
Each compensating transaction is wrapped in `try/catch`. If a compensation itself fails, it's logged and the orchestrator continues compensating remaining steps. This prevents "compensation cascades" from leaving the system in a worse state.

### 3. Full Audit Trail
Every saga and every step is persisted to `saga_transactions` and `saga_step_logs` tables. This enables:
- Post-mortem analysis of failed transactions
- Regulatory compliance and audit requirements
- Distributed tracing integration (Jaeger, Zipkin)

### 4. Idempotency by Design
All compensating transactions (`releaseReservation`, `refundPayment`, `cancelShipment`) use `Math.min()` guards or `ifPresent` checks to ensure safe re-execution. This is critical for retry scenarios.

### 5. Separation of Concerns
- `OrderSagaOrchestrator` — knows the flow, not the business logic
- `InventoryService`, `PaymentService`, `ShippingService` — know their domain, not the saga
- `SagaStep` interface — clean contract between orchestrator and participants

### 6. Inventory Reservation Pattern
Instead of immediately decrementing stock, units move from `availableQuantity` to `reservedQuantity`. This prevents overselling during in-flight sagas while ensuring accurate stock visibility.

### 7. Standardized Error Responses
The `GlobalExceptionHandler` returns consistent JSON error objects with `sagaId` and `failedStep` fields, enabling clients to correlate errors with specific transactions.

### 8. Observable State Machine
The `OrderStatus` enum represents a clear state machine (PENDING → INVENTORY_RESERVED → PAYMENT_PROCESSED → SHIPPING_SCHEDULED → COMPLETED | FAILED), making it trivial to build monitoring dashboards.

---

## Scaling to Production

To move from this demo to a production-grade system, consider these enhancements:

### 1. Async Message-Based Steps
Replace synchronous step execution with an async message queue (Apache Kafka, RabbitMQ). Each step publishes to a topic; the next step consumes it. This decouples services completely and enables horizontal scaling.

```
OrderSagaOrchestrator → Kafka → InventoryService → Kafka → PaymentService → Kafka → ShippingService
```

### 2. Persistent Saga State for Recovery
Store saga state in a durable database (PostgreSQL, MySQL). If the orchestrator crashes mid-saga, a recovery job can resume from the last known completed step using the `SagaTransaction` record.

```java
@Scheduled(fixedDelay = 60000)
void recoverStuckSagas() {
    List<SagaTransaction> stuck = sagaRepo.findByStatusAndStartedAtBefore(
        SagaStatus.STARTED, LocalDateTime.now().minusMinutes(5));
    stuck.forEach(this::resume);
}
```

### 3. Retry Policies with Exponential Backoff
Wrap step execution with `@Retryable` (Spring Retry) or a circuit breaker (Resilience4j) to handle transient failures without immediately triggering compensation.

```java
@Retryable(maxAttempts = 3, backoff = @Backoff(delay = 1000, multiplier = 2))
public void execute(Order order) throws Exception { ... }
```

### 4. Outbox Pattern for Guaranteed Delivery
Use the Transactional Outbox Pattern to ensure that messages are only published after the local database transaction commits. This prevents lost messages on network failures.

### 5. Dead Letter Queue (DLQ)
When compensation itself fails (`COMPENSATION_FAILED` status), publish to a DLQ. An operator dashboard monitors the DLQ for manual intervention, and alerts are sent via PagerDuty/Opsgenie.

### 6. Distributed Tracing
Add Micrometer Tracing (Zipkin/Jaeger) to trace the full saga across service calls, making it easy to identify latency bottlenecks and failure points in production.

```yaml
management:
  tracing:
    sampling:
      probability: 1.0
```

### 7. Replace H2 with Production Database
Swap H2 for PostgreSQL or MySQL in production. The JPA configuration in `application.yml` makes this a simple dependency and property change.

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/sagadb
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
```

### 8. API Gateway & Service Discovery
In a real microservices deployment, each "service" in this demo would be a separate Spring Boot application. An API Gateway (Spring Cloud Gateway) routes requests, and Eureka or Consul handles service discovery.

---

## Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────────┐
│                         Client (Swagger UI)                         │
└─────────────────────────────┬───────────────────────────────────────┘
                              │ POST /api/orders
                              ▼
┌─────────────────────────────────────────────────────────────────────┐
│                        OrderController                              │
└─────────────────────────────┬───────────────────────────────────────┘
                              │ startOrderSaga()
                              ▼
┌─────────────────────────────────────────────────────────────────────┐
│                   OrderSagaOrchestrator  ⭐                          │
│                                                                     │
│  ┌─────────────────────────────────────────────────────────────┐   │
│  │  SagaTransaction (persisted — full audit trail)             │   │
│  └─────────────────────────────────────────────────────────────┘   │
│                                                                     │
│  Execute:                              Compensate (on failure):     │
│  ┌──────────────────────┐              ┌──────────────────────┐    │
│  │ Step 1: ReserveInv.  │──► SUCCESS   │ Step 1: ReleaseInv.  │    │
│  └──────────────────────┘              └──────────────────────┘    │
│  ┌──────────────────────┐              ┌──────────────────────┐    │
│  │ Step 2: ProcessPay.  │──► SUCCESS   │ Step 2: RefundPay.   │    │
│  └──────────────────────┘              └──────────────────────┘    │
│  ┌──────────────────────┐              ┌──────────────────────┐    │
│  │ Step 3: SchedShip.   │──► SUCCESS   │ Step 3: CancelShip.  │    │
│  └──────────────────────┘              └──────────────────────┘    │
│                                                                     │
└─────────────────────────────────────────────────────────────────────┘
        │                    │                       │
        ▼                    ▼                       ▼
┌──────────────┐   ┌──────────────────┐   ┌──────────────────┐
│  Inventory   │   │  Payment Service │   │ Shipping Service │
│  Service     │   │                  │   │                  │
│  (H2 DB)     │   │  (H2 DB)         │   │  (H2 DB)         │
└──────────────┘   └──────────────────┘   └──────────────────┘
```
