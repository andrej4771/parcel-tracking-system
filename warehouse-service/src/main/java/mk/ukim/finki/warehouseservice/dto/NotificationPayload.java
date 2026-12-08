package mk.ukim.finki.warehouseservice.dto;

import java.util.List;

public record NotificationPayload(
        String status,
        String location,
        String createdAt,
        List<String> changedFields,
        String recipientName,
        String email
) {}