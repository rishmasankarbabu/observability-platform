package com.observabilityplatform.service;

import com.observabilityplatform.entity.MonitoredService;
import com.observabilityplatform.entity.ServiceHealthCheck;
import com.observabilityplatform.enums.HealthCheckStatus;
import com.observabilityplatform.enums.ServiceEnvironment;
import com.observabilityplatform.repository.MonitoredServiceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HealthCheckSchedulerTests {

    @Mock
    private MonitoredServiceRepository monitoredServiceRepository;

    @Mock
    private HealthCheckService healthCheckService;

    @InjectMocks
    private HealthCheckScheduler healthCheckScheduler;

    @Test
    void checksServicesReturnedByEnabledOnlyQuery() {
        MonitoredService enabledService = serviceWithId(11L);
        ServiceHealthCheck healthCheck = healthCheckResult(HealthCheckStatus.UP);
        when(monitoredServiceRepository.findAllByEnabledTrue()).thenReturn(List.of(enabledService));
        when(healthCheckService.executeCheck(11L)).thenReturn(healthCheck);

        healthCheckScheduler.checkEnabledServices();

        verify(monitoredServiceRepository).findAllByEnabledTrue();
        verify(healthCheckService).executeCheck(11L);
    }

    @Test
    void excludesDisabledServicesFromChecks() {
        MonitoredService enabledService = serviceWithId(11L);
        MonitoredService disabledService = serviceWithId(12L);
        ServiceHealthCheck healthCheck = healthCheckResult(HealthCheckStatus.UP);
        when(monitoredServiceRepository.findAllByEnabledTrue()).thenReturn(List.of(enabledService));
        when(healthCheckService.executeCheck(11L)).thenReturn(healthCheck);

        healthCheckScheduler.checkEnabledServices();

        verify(healthCheckService).executeCheck(11L);
        verify(healthCheckService, never()).executeCheck(disabledService.getId());
    }

    @Test
    void processesMultipleEnabledServices() {
        List<MonitoredService> enabledServices =
                List.of(serviceWithId(11L), serviceWithId(13L), serviceWithId(14L));
        ServiceHealthCheck healthCheck = healthCheckResult(HealthCheckStatus.UP);
        when(monitoredServiceRepository.findAllByEnabledTrue())
                .thenReturn(enabledServices);
        when(healthCheckService.executeCheck(11L)).thenReturn(healthCheck);
        when(healthCheckService.executeCheck(13L)).thenReturn(healthCheck);
        when(healthCheckService.executeCheck(14L)).thenReturn(healthCheck);

        healthCheckScheduler.checkEnabledServices();

        verify(healthCheckService).executeCheck(11L);
        verify(healthCheckService).executeCheck(13L);
        verify(healthCheckService).executeCheck(14L);
    }

    @Test
    void continuesCheckingAfterOneServiceFails() {
        List<MonitoredService> enabledServices = List.of(serviceWithId(11L), serviceWithId(13L));
        ServiceHealthCheck healthCheck = healthCheckResult(HealthCheckStatus.UP);
        when(monitoredServiceRepository.findAllByEnabledTrue())
                .thenReturn(enabledServices);
        doThrow(new IllegalStateException("sensitive failure detail"))
                .when(healthCheckService).executeCheck(11L);
        when(healthCheckService.executeCheck(13L)).thenReturn(healthCheck);

        healthCheckScheduler.checkEnabledServices();

        verify(healthCheckService).executeCheck(11L);
        verify(healthCheckService).executeCheck(13L);
    }

    private static MonitoredService serviceWithId(Long id) {
        MonitoredService service = mock(MonitoredService.class);
        when(service.getId()).thenReturn(id);
        return service;
    }

    private static ServiceHealthCheck healthCheckResult(HealthCheckStatus status) {
        MonitoredService monitoredService =
                new MonitoredService("Test", "https://test.example", null, ServiceEnvironment.DEV);
        return new ServiceHealthCheck(monitoredService, status, 1L, Instant.now(), null);
    }
}
