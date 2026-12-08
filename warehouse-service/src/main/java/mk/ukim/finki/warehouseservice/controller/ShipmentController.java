package mk.ukim.finki.warehouseservice.controller;

import jakarta.validation.Valid;
import mk.ukim.finki.warehouseservice.dto.RegisterShipmentRequest;
import mk.ukim.finki.warehouseservice.dto.RegisterShipmentResponse;
import mk.ukim.finki.warehouseservice.model.Shipment;
import mk.ukim.finki.warehouseservice.service.ShipmentService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

//import za tracking request:
import mk.ukim.finki.warehouseservice.dto.UpdateTrackingRequest;

@RestController
@RequestMapping("/api/warehouse/shipments")
public class ShipmentController {
    private final ShipmentService shipmentService;

    public ShipmentController(ShipmentService shipmentService) {
        this.shipmentService = shipmentService;
    }

    @PostMapping
    public ResponseEntity<RegisterShipmentResponse> registerShipment(
            @Valid @RequestBody RegisterShipmentRequest request) {

        Shipment shipment = shipmentService.registerShipment(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new RegisterShipmentResponse(
                        shipment.getTrackingNumber()));
    }

    // PUT ENDPOINT:
    @PutMapping("/{trackingNumber}/tracking")
    public ResponseEntity<Void> updateTracking(
            @PathVariable("trackingNumber") String trackingNumber,
            @Valid @RequestBody UpdateTrackingRequest request) {

        shipmentService.updateTracking(trackingNumber, request);

        return ResponseEntity.ok().build();
    }
}
