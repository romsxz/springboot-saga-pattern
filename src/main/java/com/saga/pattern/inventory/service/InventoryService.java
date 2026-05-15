package com.saga.pattern.inventory.service;

import com.saga.pattern.common.exception.ResourceNotFoundException;
import com.saga.pattern.inventory.model.Inventory;
import com.saga.pattern.inventory.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Manages inventory reservations and releases as part of the Saga lifecycle.
 *
 * <p><strong>Reservation Strategy:</strong>
 * When a saga step reserves inventory, units move from {@code availableQuantity}
 * to {@code reservedQuantity}. This prevents double-selling while the saga
 * continues executing. Only on saga completion are items fully "sold".
 *
 * <p><strong>Compensation Strategy:</strong>
 * When compensation runs, reserved units are moved back to available,
 * restoring the inventory to its pre-saga state.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryRepository inventoryRepository;

    /**
     * Reserves the requested quantity for a pending order.
     *
     * @throws IllegalStateException if insufficient stock is available
     */
    @Transactional
    public Inventory reserveStock(String productId, int quantity) {
        Inventory inventory = findByProductId(productId);

        if (inventory.getAvailableQuantity() < quantity) {
            throw new IllegalStateException(
                    String.format("Insufficient stock for product '%s'. Available: %d, Requested: %d",
                            productId, inventory.getAvailableQuantity(), quantity));
        }

        inventory.setAvailableQuantity(inventory.getAvailableQuantity() - quantity);
        inventory.setReservedQuantity(inventory.getReservedQuantity() + quantity);

        Inventory saved = inventoryRepository.save(inventory);
        log.info("Reserved {} units of '{}'. Remaining available: {}", quantity, productId, saved.getAvailableQuantity());
        return saved;
    }

    /**
     * Releases a previously reserved quantity back to available stock.
     * This is the compensating transaction for {@link #reserveStock}.
     */
    @Transactional
    public Inventory releaseReservation(String productId, int quantity) {
        Inventory inventory = findByProductId(productId);

        int releaseQty = Math.min(quantity, inventory.getReservedQuantity());
        inventory.setReservedQuantity(inventory.getReservedQuantity() - releaseQty);
        inventory.setAvailableQuantity(inventory.getAvailableQuantity() + releaseQty);

        Inventory saved = inventoryRepository.save(inventory);
        log.info("Released {} units of '{}' back to stock. Available: {}", releaseQty, productId, saved.getAvailableQuantity());
        return saved;
    }

    /**
     * Confirms the sale of reserved stock after a saga completes successfully.
     * Reserved units are simply decremented — they are now "sold".
     */
    @Transactional
    public void confirmSale(String productId, int quantity) {
        Inventory inventory = findByProductId(productId);
        int confirmQty = Math.min(quantity, inventory.getReservedQuantity());
        inventory.setReservedQuantity(inventory.getReservedQuantity() - confirmQty);
        inventoryRepository.save(inventory);
        log.info("Confirmed sale of {} units of '{}'", confirmQty, productId);
    }

    @Transactional
    public Inventory updateStock(String productId, int additionalQuantity) {
        Inventory inventory = findByProductId(productId);
        inventory.setAvailableQuantity(inventory.getAvailableQuantity() + additionalQuantity);
        return inventoryRepository.save(inventory);
    }

    @Transactional(readOnly = true)
    public Inventory findByProductId(String productId) {
        return inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory", productId));
    }

    @Transactional(readOnly = true)
    public List<Inventory> findAll() {
        return inventoryRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Inventory> findLowStockItems(int threshold) {
        return inventoryRepository.findLowStockItems(threshold);
    }
}
