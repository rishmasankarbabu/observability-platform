package com.observabilityplatform.sampleservice.dto;

public record OrderResponse(
        Long id,
        String item,
        int quantity,
        String status
) {
}
