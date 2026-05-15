package com.saga.pattern.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI / Swagger UI configuration.
 *
 * <p>Access Swagger UI at: <a href="http://localhost:8080/swagger-ui.html">http://localhost:8080/swagger-ui.html</a>
 */
@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI sagaPatternOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Spring Boot Saga Pattern API")
                        .version("1.0.0")
                        .description("""
                            ## Orchestration-based Saga Pattern Demo
                            
                            This API demonstrates the **Saga Pattern** for managing distributed transactions
                            in a microservices architecture. It models an e-commerce order processing flow:
                            
                            ### Saga Execution Flow
                            ```
                            POST /api/orders
                                ├── Step 1: Reserve Inventory  (with compensation: release stock)
                                ├── Step 2: Process Payment    (with compensation: refund)
                                └── Step 3: Schedule Shipping  (with compensation: cancel shipment)
                            ```
                            
                            ### Test Scenarios
                            Use the `failureScenario` field in the order request to explore all paths:
                            
                            | Scenario | What Happens | Compensations Run |
                            |----------|-------------|-------------------|
                            | `NONE` | All 3 steps succeed | None |
                            | `INVENTORY_FAILURE` | Step 1 fails | None (no rollback needed) |
                            | `PAYMENT_FAILURE` | Step 2 fails | Release inventory (Step 1) |
                            | `SHIPPING_FAILURE` | Step 3 fails | Refund payment (Step 2) + Release inventory (Step 1) |
                            
                            ### Monitoring
                            - Check `/api/saga-transactions` to see full audit logs
                            - Check `/api/inventory` to see stock changes
                            - Check `/api/payments` to see payment/refund records
                            - Check `/api/shipments` to see shipment/cancellation records
                            - H2 Console: http://localhost:8080/h2-console (JDBC URL: `jdbc:h2:mem:sagadb`)
                            """)
                        .contact(new Contact()
                                .name("Saga Pattern Demo")
                                .email("demo@sagapattern.com"))
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local Development")
                ));
    }
}
