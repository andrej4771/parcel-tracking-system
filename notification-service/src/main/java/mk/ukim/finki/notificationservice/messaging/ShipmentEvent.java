package mk.ukim.finki.notificationservice.messaging;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

record ShipmentEvent(
        @NotNull UUID eventId,
        @NotNull EventType eventType,
        @NotNull @Min(1) @Max(1) Integer schemaVersion,
        @NotBlank String trackingNumber,
        @NotNull @Positive Long shipmentVersion,
        @NotNull Instant occurredAt,
        @NotNull @Valid Payload payload
) {

    enum EventType {
        ShipmentRegistered,
        ShipmentTrackingUpdated
    }

    record Payload(
            @NotBlank String status,
            @NotBlank String location,
            @NotNull Instant createdAt,
            @NotNull List<@NotBlank String> changedFields,
            @NotBlank String recipientName,
            @NotBlank @Email String email
    ) {
    }

    boolean changesStatus() {
        return eventType == EventType.ShipmentTrackingUpdated && payload.changedFields().contains("status");
    }
}
