package com.observabilityplatform.dto;

import com.observabilityplatform.enums.ServiceEnvironment;
import com.observabilityplatform.enums.ServiceHealthStatus;

import java.time.Instant;

public record MonitoredServiceHealthResponse(
        Long serviceId,
        String serviceName,
        ServiceEnvironment environment,
        ServiceHealthStatus healthStatus,
        Instant latestHealthCheckTimestamp,
        Long latestResponseTimeMs,
        int consecutiveFailureCount
) {
}
