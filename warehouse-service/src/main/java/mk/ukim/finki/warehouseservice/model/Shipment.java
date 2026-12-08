package mk.ukim.finki.warehouseservice.model;

import java.time.Instant;

import jakarta.persistence.*;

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

}