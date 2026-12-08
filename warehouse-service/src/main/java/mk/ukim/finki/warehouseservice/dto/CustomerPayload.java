package mk.ukim.finki.warehouseservice.dto;

import java.util.List;

//podatoci za customer
public record CustomerPayload(
        String status,
        String location,
        String createdAt,
        List<String> changedFields
) {}