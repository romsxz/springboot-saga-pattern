package com.saga.pattern.inventory.repository;

import com.saga.pattern.inventory.model.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    Optional<Inventory> findByProductId(String productId);

    @Query("SELECT i FROM Inventory i WHERE i.availableQuantity <= :threshold")
    java.util.List<Inventory> findLowStockItems(@Param("threshold") int threshold);
}
