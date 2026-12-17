package com.observabilityplatform.service;

import com.observabilityplatform.entity.MonitoredService;
import com.observabilityplatform.entity.ServiceHealthCheck;
import com.observabilityplatform.enums.HealthCheckStatus;
import com.observabilityplatform.enums.ServiceEnvironment;
import com.observabilityplatform.repository.MonitoredServiceRepository;
import com.observabilityplatform.repository.ServiceHealthCheckRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@ExtendWith(MockitoExtension.class)
class HealthCheckServiceTests {

    private static final long SERVICE_ID = 42L;
    private static final String HEALTH_ENDPOINT = "https://inventory.example/actuator/health";

    @Mock
    private MonitoredServiceRepository monitoredServiceRepository;

    @Mock
    private ServiceHealthCheckRepository serviceHealthCheckRepository;

    private MockRestServiceServer mockServer;
    private HealthCheckService healthCheckService;
    private MonitoredService monitoredService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        healthCheckService = new HealthCheckService(
                monitoredServiceRepository,
                serviceHealthCheckRepository,
                builder.build()
        );
        monitoredService = new MonitoredService(
                "Inventory",
                "https://inventory.example/",
                null,
                ServiceEnvironment.DEV
        );
        when(monitoredServiceRepository.findById(SERVICE_ID)).thenReturn(Optional.of(monitoredService));
    }

    @Test
    void recordsUpForSuccessfulResponse() {
        expectHealthGet().andRespond(withSuccess());
        stubSave();

        ServiceHealthCheck result = healthCheckService.executeCheck(SERVICE_ID);

        assertThat(result.getStatus()).isEqualTo(HealthCheckStatus.UP);
        assertThat(result.getResponseTimeMs()).isNotNull().isGreaterThanOrEqualTo(0);
        assertThat(result.getCheckedAt()).isNotNull();
        assertThat(result.getErrorMessage()).isNull();
        verify(serviceHealthCheckRepository).save(result);
        mockServer.verify();
    }

    @Test
    void recordsDownAndStatusCodeForNon2xxResponse() {
        expectHealthGet().andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        stubSave();

        ServiceHealthCheck result = healthCheckService.executeCheck(SERVICE_ID);

        assertThat(result.getStatus()).isEqualTo(HealthCheckStatus.DOWN);
        assertThat(result.getErrorMessage()).isEqualTo("Health endpoint returned HTTP 503");
        assertThat(result.getResponseTimeMs()).isNotNull();
        mockServer.verify();
    }

    @Test
    void recordsDownWithSafeMessageForTimeout() throws IOException {
        expectHealthGet().andRespond(withException(new SocketTimeoutException("sensitive response detail")));
        stubSave();

        ServiceHealthCheck result = healthCheckService.executeCheck(SERVICE_ID);

        assertThat(result.getStatus()).isEqualTo(HealthCheckStatus.DOWN);
        assertThat(result.getErrorMessage()).isEqualTo("Health check timed out");
        assertThat(result.getErrorMessage()).doesNotContain("sensitive");
        mockServer.verify();
    }

    @Test
    void recordsDownWithSafeMessageForConnectionFailure() throws IOException {
        expectHealthGet().andRespond(withException(new ConnectException("private host detail")));
        stubSave();

        ServiceHealthCheck result = healthCheckService.executeCheck(SERVICE_ID);

        assertThat(result.getStatus()).isEqualTo(HealthCheckStatus.DOWN);
        assertThat(result.getErrorMessage()).isEqualTo("Health check connection failed");
        assertThat(result.getErrorMessage()).doesNotContain("private");
        mockServer.verify();
    }

    @Test
    void throwsNotFoundWhenServiceIdDoesNotExist() {
        when(monitoredServiceRepository.findById(SERVICE_ID)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> healthCheckService.executeCheck(SERVICE_ID));

        verify(serviceHealthCheckRepository, never()).save(any(ServiceHealthCheck.class));
        mockServer.verify();
    }

    @Test
    void doesNotRequestOrRecordDisabledService() {
        monitoredService.setEnabled(false);

        assertThrows(IllegalStateException.class, () -> healthCheckService.executeCheck(SERVICE_ID));

        verify(serviceHealthCheckRepository, never()).save(any(ServiceHealthCheck.class));
        mockServer.verify();
    }

    private org.springframework.test.web.client.ResponseActions expectHealthGet() {
        return mockServer.expect(requestTo(HEALTH_ENDPOINT)).andExpect(method(HttpMethod.GET));
    }

    private void stubSave() {
        when(serviceHealthCheckRepository.save(any(ServiceHealthCheck.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }
}
