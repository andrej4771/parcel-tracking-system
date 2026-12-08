package mk.ukim.finki.notificationservice.controller;

import mk.ukim.finki.notificationservice.repository.ShipmentHistoryRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/internal/shipments")
public class ShipmentHistoryController {

    private final ShipmentHistoryRepository historyRepository;

    public ShipmentHistoryController(ShipmentHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    @GetMapping("/{trackingNumber}/history")
    public List<HistoryItem> history(@PathVariable String trackingNumber) {
        return historyRepository.findByTrackingNumberOrderByShipmentVersionAscHistoryIdAsc(trackingNumber)
                .stream()
                .map(entry -> new HistoryItem(entry.getStatus(), entry.getLocation(), entry.getTimestamp()))
                .toList();
    }

    public record HistoryItem(String status, String location, Instant timestamp) {
    }
}
