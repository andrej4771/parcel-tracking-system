package com.shipping.customer_service.controller;

import com.shipping.customer_service.model.Shipment;
import com.shipping.customer_service.repository.ShipmentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

@RestController
@RequestMapping("/api/customer/shipments")
public class CustomerShipmentController {

    private final ShipmentRepository repository;
    private final RestTemplate restTemplate;

    public CustomerShipmentController(ShipmentRepository repository, RestTemplate restTemplate) {
        this.repository = repository;
        this.restTemplate = restTemplate;
    }

    @GetMapping("/{trackingNumber}")
    public ResponseEntity<Shipment> getShipment(@PathVariable String trackingNumber) {
        return repository.findById(trackingNumber)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{trackingNumber}/history")
    public ResponseEntity<?> getShipmentHistory(@PathVariable String trackingNumber) {
        if (!repository.existsById(trackingNumber)) {
            return ResponseEntity.notFound().build();
        }
        try {
            String url = "http://notification-service/internal/shipments/" + trackingNumber + "/history";
            Object history = restTemplate.getForObject(url, Object.class);
            return ResponseEntity.ok(history);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Сервисот за историја моментално е недостапен.");
        }
    }
}