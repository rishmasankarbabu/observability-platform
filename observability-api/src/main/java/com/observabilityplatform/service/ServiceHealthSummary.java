package com.observabilityplatform.service;

import com.observabilityplatform.enums.ServiceHealthStatus;

import java.time.Instant;

public record ServiceHealthSummary(
        ServiceHealthStatus status,
        Instant latestHealthCheckTimestamp,
        Long latestResponseTimeMs,
        int consecutiveFailureCount
) {
}
