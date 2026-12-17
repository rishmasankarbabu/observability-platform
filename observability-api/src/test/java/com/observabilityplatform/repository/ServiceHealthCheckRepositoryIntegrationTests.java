package com.observabilityplatform.repository;

import com.observabilityplatform.entity.MonitoredService;
import com.observabilityplatform.entity.ServiceHealthCheck;
import com.observabilityplatform.enums.HealthCheckStatus;
import com.observabilityplatform.enums.ServiceEnvironment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class ServiceHealthCheckRepositoryIntegrationTests {

    @Autowired
    private MonitoredServiceRepository monitoredServiceRepository;

    @Autowired
    private ServiceHealthCheckRepository serviceHealthCheckRepository;

    @Test
    void savesAndLoadsHealthCheckWithNullableResponseTime() {
        MonitoredService monitoredService = monitoredServiceRepository.saveAndFlush(
                new MonitoredService(
                        "health-check-repository-test",
                        "https://health-check.example",
                        null,
                        ServiceEnvironment.DEV
                )
        );
        Instant checkedAt = Instant.parse("2026-12-17T12:00:00Z");
        ServiceHealthCheck saved = serviceHealthCheckRepository.saveAndFlush(
                new ServiceHealthCheck(
                        monitoredService,
                        HealthCheckStatus.DOWN,
                        null,
                        checkedAt,
                        "Connection failed"
                )
        );

        ServiceHealthCheck loaded = serviceHealthCheckRepository.findById(saved.getId()).orElseThrow();

        assertThat(loaded.getMonitoredService().getId()).isEqualTo(monitoredService.getId());
        assertThat(loaded.getStatus()).isEqualTo(HealthCheckStatus.DOWN);
        assertThat(loaded.getResponseTimeMs()).isNull();
        assertThat(loaded.getCheckedAt()).isEqualTo(checkedAt);
        assertThat(loaded.getErrorMessage()).isEqualTo("Connection failed");
    }
}
