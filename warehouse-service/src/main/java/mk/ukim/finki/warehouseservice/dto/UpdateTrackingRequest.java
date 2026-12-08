package mk.ukim.finki.warehouseservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import mk.ukim.finki.warehouseservice.model.ShipmentStatus;

public record UpdateTrackingRequest(
        @NotNull ShipmentStatus status,
        @NotBlank String location
) {}

