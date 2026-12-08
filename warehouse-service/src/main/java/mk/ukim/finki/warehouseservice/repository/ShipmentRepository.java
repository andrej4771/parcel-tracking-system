package mk.ukim.finki.warehouseservice.repository;

import mk.ukim.finki.warehouseservice.model.Shipment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

//novi imports za azuriranje:
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface ShipmentRepository extends JpaRepository<Shipment, String> {
    @Query(value = "SELECT NEXT VALUE FOR shipment_tracking_seq", nativeQuery = true)
    long getNextTrackingNumber();

    // nov metod za update:

    // koristime 'lock', so PESSIMISTIC_WRITE ja zaklucuvame konkretnata pratka
    // za azuriranje dodeka ne se zavrsi transakcijata.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Shipment s WHERE s.trackingNumber = :trackingNumber")
    Optional<Shipment> findForUpdate(
            @Param("trackingNumber") String trackingNumber);

}