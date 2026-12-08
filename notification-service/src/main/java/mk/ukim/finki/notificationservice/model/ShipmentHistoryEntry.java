package mk.ukim.finki.notificationservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "shipment_history",
        uniqueConstraints = @UniqueConstraint(name = "uk_shipment_history_event_id", columnNames = "event_id"),
        indexes = @Index(name = "idx_shipment_history_tracking_version", columnList = "tracking_number, shipment_version"))
public class ShipmentHistoryEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long historyId;

    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Column(name = "tracking_number", nullable = false)
    private String trackingNumber;

    @Column(nullable = false)
    private String recipientName;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private String location;

    @Column(name = "event_timestamp", nullable = false)
    private Instant timestamp;

    @Column(name = "shipment_version", nullable = false)
    private long shipmentVersion;

    protected ShipmentHistoryEntry() {
    }

    public ShipmentHistoryEntry(UUID eventId, String trackingNumber, String recipientName, String email,
                                String status, String location, Instant timestamp, long shipmentVersion) {
        this.eventId = eventId;
        this.trackingNumber = trackingNumber;
        this.recipientName = recipientName;
        this.email = email;
        this.status = status;
        this.location = location;
        this.timestamp = timestamp;
        this.shipmentVersion = shipmentVersion;
    }

    public String getStatus() {
        return status;
    }

    public String getLocation() {
        return location;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
