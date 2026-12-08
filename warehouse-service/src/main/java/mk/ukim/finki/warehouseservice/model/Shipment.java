package mk.ukim.finki.warehouseservice.model;

import java.time.Instant;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

@Entity
@Table(name = "shipments")
public class Shipment {

    @Id
    @Column(nullable = false, updatable = false)
    private String trackingNumber;

    @Column(nullable = false)
    private String recipientName;

    @Column(nullable = false)
    private String address;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private String location;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private long shipmentVersion;

    public Shipment() {

    }

    public Shipment(String trackingNumber, String recipientName,
            String address, String email, String location) {

        this.trackingNumber = trackingNumber;
        this.recipientName = recipientName;
        this.address = address;
        this.email = email;
        this.location = location;
        this.status = "REGISTERED";
        this.createdAt = Instant.now();
        this.shipmentVersion = 1;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public String getAddress() {
        return address;
    }

    public String getEmail() {
        return email;
    }

    public String getStatus() {
        return status;
    }

    public String getLocation() {
        return location;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public long getShipmentVersion() {
        return shipmentVersion;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public void setShipmentVersion(long shipmentVersion) {
        this.shipmentVersion = shipmentVersion;
    }

    
}