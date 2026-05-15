package com.saga.pattern.config;

import com.saga.pattern.inventory.model.Inventory;
import com.saga.pattern.inventory.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Seeds the database with sample inventory data on application startup.
 *
 * <p>Pre-loaded products allow developers to immediately test all saga scenarios
 * via Swagger UI without any manual setup.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final InventoryRepository inventoryRepository;

    @Override
    public void run(String... args) {
        if (inventoryRepository.count() > 0) {
            return;
        }

        List<Inventory> products = List.of(
                Inventory.builder()
                        .productId("PROD-001")
                        .productName("MacBook Pro 16\"")
                        .category("Laptops")
                        .unitPrice(new BigDecimal("2499.99"))
                        .availableQuantity(50)
                        .reservedQuantity(0)
                        .build(),

                Inventory.builder()
                        .productId("PROD-002")
                        .productName("Apple Magic Mouse")
                        .category("Accessories")
                        .unitPrice(new BigDecimal("79.99"))
                        .availableQuantity(200)
                        .reservedQuantity(0)
                        .build(),

                Inventory.builder()
                        .productId("PROD-003")
                        .productName("Mechanical Keyboard")
                        .category("Accessories")
                        .unitPrice(new BigDecimal("149.99"))
                        .availableQuantity(75)
                        .reservedQuantity(0)
                        .build(),

                Inventory.builder()
                        .productId("PROD-004")
                        .productName("4K Ultra-Wide Monitor")
                        .category("Monitors")
                        .unitPrice(new BigDecimal("899.99"))
                        .availableQuantity(30)
                        .reservedQuantity(0)
                        .build(),

                Inventory.builder()
                        .productId("PROD-005")
                        .productName("Sony WH-1000XM5 Headphones")
                        .category("Audio")
                        .unitPrice(new BigDecimal("349.99"))
                        .availableQuantity(100)
                        .reservedQuantity(0)
                        .build()
        );

        inventoryRepository.saveAll(products);

        log.info("══════════════════════════════════════════════════════");
        log.info("  Saga Pattern Demo — Sample Data Loaded");
        log.info("  5 products seeded into inventory.");
        log.info("  Swagger UI: http://localhost:8080/swagger-ui.html");
        log.info("  H2 Console: http://localhost:8080/h2-console");
        log.info("══════════════════════════════════════════════════════");
    }
}
