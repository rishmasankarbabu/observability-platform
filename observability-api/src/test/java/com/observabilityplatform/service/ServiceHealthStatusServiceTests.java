package com.observabilityplatform.service;

import com.observabilityplatform.entity.MonitoredService;
import com.observabilityplatform.entity.ServiceHealthCheck;
import com.observabilityplatform.enums.HealthCheckStatus;
import com.observabilityplatform.enums.ServiceEnvironment;
import com.observabilityplatform.enums.ServiceHealthStatus;
import com.observabilityplatform.repository.ServiceHealthCheckRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServiceHealthStatusServiceTests {

    private static final long SERVICE_ID = 42L;
    private static final Instant NOW = Instant.parse("2026-12-17T22:00:00Z");
    private static final Duration AVAILABILITY_WINDOW = Duration.ofMinutes(5);

    @Mock
    private ServiceHealthCheckRepository serviceHealthCheckRepository;

    private ServiceHealthStatusService serviceHealthStatusService;

    @BeforeEach
    void setUp() {
        serviceHealthStatusService = new ServiceHealthStatusService(
                serviceHealthCheckRepository,
                AVAILABILITY_WINDOW,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void returnsUnknownWhenThereAreNoChecksInTheAvailabilityWindow() {
        when(serviceHealthCheckRepository
                .findByMonitoredService_IdAndCheckedAtGreaterThanEqualOrderByCheckedAtDescIdDesc(
                        SERVICE_ID, NOW.minus(AVAILABILITY_WINDOW)))
                .thenReturn(List.of());

        assertThat(serviceHealthStatusService.calculateStatus(SERVICE_ID))
                .isEqualTo(ServiceHealthStatus.UNKNOWN);
        verify(serviceHealthCheckRepository, never()).save(any(ServiceHealthCheck.class));
    }

    @Test
    void returnsHealthyWhenNewestCheckIsUp() {
        whenRecentChecks(List.of(
                check(HealthCheckStatus.UP, NOW.minusSeconds(10)),
                check(HealthCheckStatus.DOWN, NOW.minusSeconds(20)),
                check(HealthCheckStatus.DOWN, NOW.minusSeconds(30)),
                check(HealthCheckStatus.DOWN, NOW.minusSeconds(40))
        ));

        assertThat(serviceHealthStatusService.calculateStatus(SERVICE_ID))
                .isEqualTo(ServiceHealthStatus.HEALTHY);
    }

    @Test
    void returnsDegradedForOneConsecutiveFailure() {
        whenRecentChecks(List.of(
                check(HealthCheckStatus.DOWN, NOW.minusSeconds(10)),
                check(HealthCheckStatus.UP, NOW.minusSeconds(20))
        ));

        assertThat(serviceHealthStatusService.calculateStatus(SERVICE_ID))
                .isEqualTo(ServiceHealthStatus.DEGRADED);
    }

    @Test
    void returnsDegradedForTwoConsecutiveFailures() {
        whenRecentChecks(List.of(
                check(HealthCheckStatus.DOWN, NOW.minusSeconds(10)),
                check(HealthCheckStatus.DOWN, NOW.minusSeconds(20)),
                check(HealthCheckStatus.UP, NOW.minusSeconds(30))
        ));

        assertThat(serviceHealthStatusService.calculateStatus(SERVICE_ID))
                .isEqualTo(ServiceHealthStatus.DEGRADED);
    }

    @Test
    void returnsDownForThreeOrMoreConsecutiveFailures() {
        whenRecentChecks(List.of(
                check(HealthCheckStatus.DOWN, NOW.minusSeconds(10)),
                check(HealthCheckStatus.DOWN, NOW.minusSeconds(20)),
                check(HealthCheckStatus.DOWN, NOW.minusSeconds(30)),
                check(HealthCheckStatus.DOWN, NOW.minusSeconds(40)),
                check(HealthCheckStatus.UP, NOW.minusSeconds(50))
        ));

        assertThat(serviceHealthStatusService.calculateStatus(SERVICE_ID))
                .isEqualTo(ServiceHealthStatus.DOWN);
    }

    private void whenRecentChecks(List<ServiceHealthCheck> checks) {
        when(serviceHealthCheckRepository
                .findByMonitoredService_IdAndCheckedAtGreaterThanEqualOrderByCheckedAtDescIdDesc(
                        SERVICE_ID, NOW.minus(AVAILABILITY_WINDOW)))
                .thenReturn(checks);
    }

    private static ServiceHealthCheck check(HealthCheckStatus status, Instant checkedAt) {
        MonitoredService monitoredService =
                new MonitoredService("Inventory", "https://inventory.example", null, ServiceEnvironment.DEV);
        return new ServiceHealthCheck(monitoredService, status, 1L, checkedAt, null);
    }
}
