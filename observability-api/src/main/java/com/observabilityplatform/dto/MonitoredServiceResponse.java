package com.observabilityplatform.dto;

import com.observabilityplatform.enums.ServiceEnvironment;

import java.time.Instant;

public record MonitoredServiceResponse(
        Long id,
        String name,
        String baseUrl,
        String description,
        ServiceEnvironment environment,
        boolean enabled,
        Instant createdAt,
        Instant updatedAt
) {
}
