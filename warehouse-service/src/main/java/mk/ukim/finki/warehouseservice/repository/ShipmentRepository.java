package mk.ukim.finki.warehouseservice.repository;

import mk.ukim.finki.warehouseservice.model.Shipment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ShipmentRepository extends JpaRepository<Shipment, String> {

}