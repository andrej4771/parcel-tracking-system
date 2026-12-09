package com.shipping.customer_service.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Shipment {

    @Id
    private String trackingNumber;
    private String status;
    private String location;
    private String createdAt;
    private Integer shipmentVersion;

    public Shipment() {
    }

    public String getTrackingNumber() { return trackingNumber; }
    public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public Integer getShipmentVersion() { return shipmentVersion; }
    public void setShipmentVersion(Integer shipmentVersion) { this.shipmentVersion = shipmentVersion; }
}