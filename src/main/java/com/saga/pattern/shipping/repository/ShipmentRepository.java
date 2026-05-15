package com.saga.pattern.shipping.repository;

import com.saga.pattern.common.enums.ShipmentStatus;
import com.saga.pattern.shipping.model.Shipment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ShipmentRepository extends JpaRepository<Shipment, Long> {

    Optional<Shipment> findByOrderId(Long orderId);

    List<Shipment> findByCustomerId(String customerId);

    List<Shipment> findByStatus(ShipmentStatus status);
}
