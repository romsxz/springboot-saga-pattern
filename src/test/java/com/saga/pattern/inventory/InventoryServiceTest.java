package com.saga.pattern.inventory;

import com.saga.pattern.common.exception.ResourceNotFoundException;
import com.saga.pattern.inventory.model.Inventory;
import com.saga.pattern.inventory.repository.InventoryRepository;
import com.saga.pattern.inventory.service.InventoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link InventoryService}.
 *
 * <p>Tests verify the reservation and compensation logic that forms
 * the foundation of saga consistency guarantees.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("InventoryService Tests")
class InventoryServiceTest {

    @Mock
    private InventoryRepository inventoryRepository;

    @InjectMocks
    private InventoryService inventoryService;

    private Inventory inventory;

    @BeforeEach
    void setUp() {
        inventory = Inventory.builder()
                .id(1L)
                .productId("PROD-001")
                .productName("MacBook Pro")
                .category("Laptops")
                .unitPrice(new BigDecimal("2499.99"))
                .availableQuantity(50)
                .reservedQuantity(0)
                .build();
    }

    @Test
    @DisplayName("Reserve stock: deducts from available and adds to reserved")
    void givenSufficientStock_whenReserveStock_thenQuantityMovesToReserved() {
        when(inventoryRepository.findByProductId("PROD-001")).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Inventory result = inventoryService.reserveStock("PROD-001", 10);

        assertThat(result.getAvailableQuantity()).isEqualTo(40);
        assertThat(result.getReservedQuantity()).isEqualTo(10);
        verify(inventoryRepository).save(inventory);
    }

    @Test
    @DisplayName("Reserve stock fails: throws when insufficient quantity")
    void givenInsufficientStock_whenReserveStock_thenThrowsIllegalStateException() {
        inventory.setAvailableQuantity(5);
        when(inventoryRepository.findByProductId("PROD-001")).thenReturn(Optional.of(inventory));

        assertThatThrownBy(() -> inventoryService.reserveStock("PROD-001", 10))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient stock")
                .hasMessageContaining("Available: 5")
                .hasMessageContaining("Requested: 10");

        verify(inventoryRepository, never()).save(any());
    }

    @Test
    @DisplayName("Release reservation: moves quantity back from reserved to available (compensation)")
    void givenReservedStock_whenReleaseReservation_thenQuantityRestoredToAvailable() {
        inventory.setAvailableQuantity(40);
        inventory.setReservedQuantity(10);
        when(inventoryRepository.findByProductId("PROD-001")).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Inventory result = inventoryService.releaseReservation("PROD-001", 10);

        assertThat(result.getAvailableQuantity()).isEqualTo(50);
        assertThat(result.getReservedQuantity()).isEqualTo(0);
    }

    @Test
    @DisplayName("Confirm sale: reduces reserved quantity without affecting available")
    void givenReservedStock_whenConfirmSale_thenReservedQuantityDecreases() {
        inventory.setAvailableQuantity(40);
        inventory.setReservedQuantity(10);
        when(inventoryRepository.findByProductId("PROD-001")).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        inventoryService.confirmSale("PROD-001", 10);

        assertThat(inventory.getReservedQuantity()).isEqualTo(0);
        assertThat(inventory.getAvailableQuantity()).isEqualTo(40);
    }

    @Test
    @DisplayName("Find by productId throws when product does not exist")
    void givenNonExistentProduct_whenFindByProductId_thenThrowsResourceNotFoundException() {
        when(inventoryRepository.findByProductId("PROD-999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.findByProductId("PROD-999"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("PROD-999");
    }

    @Test
    @DisplayName("Reserve exactly available quantity succeeds")
    void givenExactAvailableQuantity_whenReserveStock_thenSucceeds() {
        inventory.setAvailableQuantity(5);
        when(inventoryRepository.findByProductId("PROD-001")).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Inventory result = inventoryService.reserveStock("PROD-001", 5);

        assertThat(result.getAvailableQuantity()).isEqualTo(0);
        assertThat(result.getReservedQuantity()).isEqualTo(5);
    }
}
