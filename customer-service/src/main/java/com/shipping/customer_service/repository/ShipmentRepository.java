package com.shipping.customer_service.repository;

import com.shipping.customer_service.model.Shipment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShipmentRepository extends JpaRepository<Shipment, String> {
}