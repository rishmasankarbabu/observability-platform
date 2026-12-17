package com.observabilityplatform.controller;

import com.observabilityplatform.dto.CreateMonitoredServiceRequest;
import com.observabilityplatform.dto.MonitoredServiceHealthResponse;
import com.observabilityplatform.dto.MonitoredServiceResponse;
import com.observabilityplatform.dto.UpdateMonitoredServiceEnabledRequest;
import com.observabilityplatform.dto.UpdateMonitoredServiceRequest;
import com.observabilityplatform.entity.MonitoredService;
import com.observabilityplatform.service.MonitoredServiceService;
import com.observabilityplatform.service.ServiceHealthStatusService;
import com.observabilityplatform.service.ServiceHealthSummary;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/services")
public class MonitoredServiceController {

    private final MonitoredServiceService monitoredServiceService;
    private final ServiceHealthStatusService serviceHealthStatusService;

    public MonitoredServiceController(
            MonitoredServiceService monitoredServiceService,
            ServiceHealthStatusService serviceHealthStatusService) {
        this.monitoredServiceService = monitoredServiceService;
        this.serviceHealthStatusService = serviceHealthStatusService;
    }

    @PostMapping
    public ResponseEntity<MonitoredServiceResponse> register(
            @Valid @RequestBody CreateMonitoredServiceRequest request) {
        MonitoredService monitoredService = new MonitoredService(
                request.name(),
                request.baseUrl(),
                request.description(),
                request.environment()
        );
        MonitoredService registeredService = monitoredServiceService.register(monitoredService);
        URI location = ServletUriComponentsBuilder
        .fromCurrentRequest()
        .path("/{id}")
        .buildAndExpand(registeredService.getId())
        .toUri();

        return ResponseEntity.created(location).body(toResponse(registeredService));
    }

    @PutMapping("/{id}")
    public ResponseEntity<MonitoredServiceResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateMonitoredServiceRequest request) {
        MonitoredService updatedService = monitoredServiceService.update(id, request);
        return ResponseEntity.ok(toResponse(updatedService));
    }

    @PatchMapping("/{id}/enabled")
    public ResponseEntity<MonitoredServiceResponse> setEnabled(
            @PathVariable Long id,
            @Valid @RequestBody UpdateMonitoredServiceEnabledRequest request) {
        MonitoredService updatedService = monitoredServiceService.setEnabled(id, request.enabled());
        return ResponseEntity.ok(toResponse(updatedService));
    }

    @GetMapping
    public ResponseEntity<List<MonitoredServiceResponse>> getAll() {
        List<MonitoredServiceResponse> responses = monitoredServiceService.getAll().stream()
                .map(MonitoredServiceController::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}")
    public ResponseEntity<MonitoredServiceResponse> getById(@PathVariable Long id) {
        MonitoredService monitoredService = monitoredServiceService.getById(id);
        return ResponseEntity.ok(toResponse(monitoredService));
    }

    @GetMapping("/{id}/health")
    public ResponseEntity<MonitoredServiceHealthResponse> getHealth(@PathVariable Long id) {
        MonitoredService monitoredService = monitoredServiceService.getById(id);
        ServiceHealthSummary healthSummary = serviceHealthStatusService.calculateHealth(id);
        MonitoredServiceHealthResponse response = new MonitoredServiceHealthResponse(
                monitoredService.getId(),
                monitoredService.getName(),
                monitoredService.getEnvironment(),
                healthSummary.status(),
                healthSummary.latestHealthCheckTimestamp(),
                healthSummary.latestResponseTimeMs(),
                healthSummary.consecutiveFailureCount()
        );
        return ResponseEntity.ok(response);
    }

    private static MonitoredServiceResponse toResponse(MonitoredService monitoredService) {
        return new MonitoredServiceResponse(
                monitoredService.getId(),
                monitoredService.getName(),
                monitoredService.getBaseUrl(),
                monitoredService.getDescription(),
                monitoredService.getEnvironment(),
                monitoredService.isEnabled(),
                monitoredService.getCreatedAt(),
                monitoredService.getUpdatedAt()
        );
    }
}
