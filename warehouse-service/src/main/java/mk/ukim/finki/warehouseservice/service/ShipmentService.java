package mk.ukim.finki.warehouseservice.service;

//celata poenta na service sekcijata e

//da se generira identifikacionen broj pr.MK00001
//i da se kreira Shipment objekt

import mk.ukim.finki.warehouseservice.model.Shipment;
import mk.ukim.finki.warehouseservice.repository.ShipmentRepository;
import mk.ukim.finki.warehouseservice.dto.RegisterShipmentRequest;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

//novi imports za azuriranje:
import mk.ukim.finki.warehouseservice.dto.UpdateTrackingRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

//implementacija na afterCommit
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.ArrayList;

//

@Service
public class ShipmentService {

    private final ShipmentRepository shipmentRepository;
    private final ShipmentEventPublisher eventPublisher;

    public ShipmentService(
            ShipmentRepository shipmentRepository,
            ShipmentEventPublisher eventPublisher) {

        this.shipmentRepository = shipmentRepository;
        this.eventPublisher = eventPublisher;
    }

    // se izvrshuvaat transakciski operaciite
    @Transactional
    public Shipment registerShipment(RegisterShipmentRequest request) {

        long nextNumber = shipmentRepository.getNextTrackingNumber();

        String trackingNumber = String.format(
                Locale.ROOT, "MK%05d", nextNumber);
        // mk%05d formatira broj so najmalku 5 cifri
        Shipment shipment = new Shipment(
                trackingNumber,
                request.recipientName(),
                request.address(),
                request.email(),
                request.location());

        Shipment savedShipment = shipmentRepository.save(shipment);

        publishAfterCommit(
                savedShipment,
                "ShipmentRegistered",
                List.of());

        return savedShipment;
    }

    // nova metoda za update/azuriranje:
    @Transactional
    public Shipment updateTracking(String trackingNumber,
            UpdateTrackingRequest request) {

        // pratkata ne postoi? 404
        Shipment shipment = shipmentRepository
                .findForUpdate(trackingNumber)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Shipment not found"));

        // promenet status, azuriranje *dodaden update da mora da ima format na vlezot
        boolean statusChanged = !shipment.getStatus().equals(request.status().name());

        // promeneta lokacija, azuriranje
        boolean locationChanged = !shipment.getLocation().equals(request.location());

        // proveruvame dali nitu status nitu lolaci se promeneti
        if (!statusChanged && !locationChanged) {
            return shipment;
        }

        // so ova evidentirame koi atributi bile promeneti
        List<String> changedFields = new ArrayList<>();

        if (statusChanged) {
            shipment.setStatus(request.status().name());
            changedFields.add("status");
        }

        if (locationChanged) {
            shipment.setLocation(request.location());
            changedFields.add("location");
        }

        // ako ima promeni verzijata se zgolemuva za 1
        shipment.setShipmentVersion(
                shipment.getShipmentVersion() + 1);

        Shipment savedShipment = shipmentRepository.save(shipment);

        publishAfterCommit(
                savedShipment,
                "ShipmentTrackingUpdated",
                changedFields);

        return savedShipment;
    }

    private void publishAfterCommit(
            Shipment shipment,
            String eventType,
            List<String> changedFields) {

        // transactionsmanager ovozmozuva povrzuvanje so tekovna transakcija
        // registers registrira dopolnitelna operacija vo zivoten ciklus na transakcija
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    // se povikuva po uspesen commit
                    @Override
                    public void afterCommit() {
                        // kreira i gi isprakja dvete json poraki
                        eventPublisher.publish(
                                shipment,
                                eventType,
                                changedFields);
                    }
                });
    }
}

// ако испраќањето во afterCommit() не успее,
// можно е HTTP барањето да врати грешка иако пратката веќе е зачувана во
// базата.
// Ова ќе го решаваме со Transactional Outbox во понатамошната имплементација.