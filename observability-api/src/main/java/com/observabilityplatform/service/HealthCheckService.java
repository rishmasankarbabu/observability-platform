package com.observabilityplatform.service;

import com.observabilityplatform.entity.MonitoredService;
import com.observabilityplatform.entity.ServiceHealthCheck;
import com.observabilityplatform.enums.HealthCheckStatus;
import com.observabilityplatform.repository.MonitoredServiceRepository;
import com.observabilityplatform.repository.ServiceHealthCheckRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpTimeoutException;
import java.time.Instant;

@Service
public class HealthCheckService {

    private final MonitoredServiceRepository monitoredServiceRepository;
    private final ServiceHealthCheckRepository serviceHealthCheckRepository;
    private final RestClient restClient;

    public HealthCheckService(
            MonitoredServiceRepository monitoredServiceRepository,
            ServiceHealthCheckRepository serviceHealthCheckRepository,
            RestClient healthCheckRestClient) {
        this.monitoredServiceRepository = monitoredServiceRepository;
        this.serviceHealthCheckRepository = serviceHealthCheckRepository;
        this.restClient = healthCheckRestClient;
    }

    public ServiceHealthCheck executeCheck(Long monitoredServiceId) {
        MonitoredService monitoredService = monitoredServiceRepository.findById(monitoredServiceId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Monitored service not found: " + monitoredServiceId));
        if (!monitoredService.isEnabled()) {
            throw new IllegalStateException("Cannot check a disabled monitored service");
        }

        Instant checkedAt = Instant.now();
        long startTime = System.nanoTime();
        HealthCheckStatus status;
        String errorMessage = null;
        try {
            HttpStatusCode responseStatus = restClient.get()
                    .uri(healthEndpoint(monitoredService))
                    .exchange((request, response) -> response.getStatusCode());
            status = responseStatus.is2xxSuccessful() ? HealthCheckStatus.UP : HealthCheckStatus.DOWN;
            if (status == HealthCheckStatus.DOWN) {
                errorMessage = "Health endpoint returned HTTP " + responseStatus.value();
            }
        } catch (RestClientException exception) {
            status = HealthCheckStatus.DOWN;
            errorMessage = sanitizedErrorMessage(exception);
        }

        long responseTimeMs = (System.nanoTime() - startTime) / 1_000_000;
        ServiceHealthCheck healthCheck = new ServiceHealthCheck(
                monitoredService,
                status,
                responseTimeMs,
                checkedAt,
                errorMessage
        );
        return serviceHealthCheckRepository.save(healthCheck);
    }

    private static URI healthEndpoint(MonitoredService monitoredService) {
        String baseUrl = monitoredService.getBaseUrl().replaceAll("/+$", "");
        return URI.create(baseUrl + "/actuator/health");
    }

    private static String sanitizedErrorMessage(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException) {
                return "Health check timed out";
            }
            if (cause instanceof ConnectException
                    || cause instanceof UnknownHostException
                    || cause instanceof NoRouteToHostException) {
                return "Health check connection failed";
            }
            if (cause.getCause() == cause) {
                break;
            }
        }
        return "Health check request failed";
    }
}
