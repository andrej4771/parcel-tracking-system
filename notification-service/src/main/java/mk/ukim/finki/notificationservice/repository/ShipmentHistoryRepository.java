package mk.ukim.finki.notificationservice.repository;

import mk.ukim.finki.notificationservice.model.ShipmentHistoryEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ShipmentHistoryRepository extends JpaRepository<ShipmentHistoryEntry, Long> {

    boolean existsByEventId(UUID eventId);

    List<ShipmentHistoryEntry> findByTrackingNumberOrderByShipmentVersionAscHistoryIdAsc(String trackingNumber);
}
