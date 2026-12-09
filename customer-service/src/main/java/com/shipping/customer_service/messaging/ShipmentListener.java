package com.shipping.customer_service.messaging;

import com.shipping.customer_service.dto.ShipmentEventDTO;
import com.shipping.customer_service.model.Shipment;
import com.shipping.customer_service.repository.ShipmentRepository;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ShipmentListener {

    private final ShipmentRepository repository;

    public ShipmentListener(ShipmentRepository repository) {
        this.repository = repository;
    }

    @RabbitListener(queues = "shipment.customer.queue")
    public void handleShipmentEvent(ShipmentEventDTO event) {
        if (event == null || event.getTrackingNumber() == null || event.getPayload() == null) {
            return;
        }

        Shipment existing = repository.findById(event.getTrackingNumber()).orElse(null);

        if (existing == null) {
            Shipment s = new Shipment();
            s.setTrackingNumber(event.getTrackingNumber());
            s.setStatus(event.getPayload().getStatus());
            s.setLocation(event.getPayload().getLocation());
            s.setCreatedAt(event.getPayload().getCreatedAt());
            s.setShipmentVersion(event.getShipmentVersion());
            repository.save(s);
            return;
        }

        if (event.getShipmentVersion() != null && event.getShipmentVersion() > existing.getShipmentVersion()) {
            existing.setStatus(event.getPayload().getStatus());
            existing.setLocation(event.getPayload().getLocation());
            existing.setShipmentVersion(event.getShipmentVersion());
            repository.save(existing);
        }
    }
}