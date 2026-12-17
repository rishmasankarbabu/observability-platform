package com.observabilityplatform.service;

import com.observabilityplatform.entity.ServiceHealthCheck;
import com.observabilityplatform.enums.HealthCheckStatus;
import com.observabilityplatform.enums.ServiceHealthStatus;
import com.observabilityplatform.repository.ServiceHealthCheckRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
public class ServiceHealthStatusService {

    private final ServiceHealthCheckRepository serviceHealthCheckRepository;
    private final Duration availabilityWindow;
    private final Clock clock;

    public ServiceHealthStatusService(
            ServiceHealthCheckRepository serviceHealthCheckRepository,
            @Value("${health-check.availability-window:5m}") Duration availabilityWindow,
            Clock clock) {
        this.serviceHealthCheckRepository = serviceHealthCheckRepository;
        this.availabilityWindow = Objects.requireNonNull(availabilityWindow, "availabilityWindow is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    public ServiceHealthSummary calculateHealth(Long monitoredServiceId) {
        Instant windowStart = clock.instant().minus(availabilityWindow);
        List<ServiceHealthCheck> recentChecks = serviceHealthCheckRepository
                .findByMonitoredService_IdAndCheckedAtGreaterThanEqualOrderByCheckedAtDescIdDesc(
                        monitoredServiceId,
                        windowStart
                );
        if (recentChecks.isEmpty()) {
            return new ServiceHealthSummary(ServiceHealthStatus.UNKNOWN, null, null, 0);
        }

        int consecutiveFailures = 0;
        for (ServiceHealthCheck check : recentChecks) {
            if (check.getStatus() != HealthCheckStatus.DOWN) {
                break;
            }
            consecutiveFailures++;
        }

        ServiceHealthStatus status;
        if (consecutiveFailures >= 3) {
            status = ServiceHealthStatus.DOWN;
        } else if (consecutiveFailures > 0) {
            status = ServiceHealthStatus.DEGRADED;
        } else {
            status = ServiceHealthStatus.HEALTHY;
        }

        ServiceHealthCheck latestCheck = recentChecks.get(0);
        return new ServiceHealthSummary(
                status,
                latestCheck.getCheckedAt(),
                latestCheck.getResponseTimeMs(),
                consecutiveFailures
        );
    }

    public ServiceHealthStatus calculateStatus(Long monitoredServiceId) {
        return calculateHealth(monitoredServiceId).status();
    }
}
