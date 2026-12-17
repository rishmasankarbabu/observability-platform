package com.observabilityplatform.service;

import com.observabilityplatform.entity.MonitoredService;
import com.observabilityplatform.entity.ServiceHealthCheck;
import com.observabilityplatform.enums.HealthCheckStatus;
import com.observabilityplatform.repository.MonitoredServiceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class HealthCheckScheduler {

    private static final Logger logger = LoggerFactory.getLogger(HealthCheckScheduler.class);

    private final MonitoredServiceRepository monitoredServiceRepository;
    private final HealthCheckService healthCheckService;

    public HealthCheckScheduler(
            MonitoredServiceRepository monitoredServiceRepository,
            HealthCheckService healthCheckService) {
        this.monitoredServiceRepository = monitoredServiceRepository;
        this.healthCheckService = healthCheckService;
    }

    @Scheduled(
            fixedDelayString = "${health-check.schedule-interval:30s}",
            initialDelayString = "${health-check.schedule-interval:30s}"
    )
    public void checkEnabledServices() {
        for (MonitoredService monitoredService : monitoredServiceRepository.findAllByEnabledTrue()) {
            try {
                ServiceHealthCheck result = healthCheckService.executeCheck(monitoredService.getId());
                if (result.getStatus() == HealthCheckStatus.DOWN) {
                    logger.warn("Health check recorded DOWN for monitored service id {}",
                            monitoredService.getId());
                }
            } catch (RuntimeException exception) {
                logger.warn(
                        "Health check execution failed for monitored service id {} ({})",
                        monitoredService.getId(),
                        exception.getClass().getSimpleName()
                );
            }
        }
    }
}
