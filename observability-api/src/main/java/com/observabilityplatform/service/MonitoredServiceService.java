package com.observabilityplatform.service;

import com.observabilityplatform.entity.MonitoredService;
import com.observabilityplatform.dto.UpdateMonitoredServiceRequest;
import com.observabilityplatform.repository.MonitoredServiceRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
public class MonitoredServiceService {

    private final MonitoredServiceRepository monitoredServiceRepository;

    public MonitoredServiceService(MonitoredServiceRepository monitoredServiceRepository) {
        this.monitoredServiceRepository = monitoredServiceRepository;
    }

    public MonitoredService register(MonitoredService monitoredService) {
        if (monitoredServiceRepository.existsByNameAndEnvironment(
                monitoredService.getName(), monitoredService.getEnvironment())) {
            throw new IllegalArgumentException(
                    "A monitored service with this name and environment already exists");
        }
        return monitoredServiceRepository.save(monitoredService);
    }

    public MonitoredService getById(Long id) {
        return monitoredServiceRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Monitored service not found: " + id));
    }

    public MonitoredService update(Long id, UpdateMonitoredServiceRequest request) {
        MonitoredService monitoredService = getById(id);
        boolean nameAndEnvironmentBelongToAnotherService = monitoredServiceRepository
                .findByNameAndEnvironment(request.name(), request.environment())
                .filter(existingService -> !Objects.equals(existingService.getId(), monitoredService.getId()))
                .isPresent();
        if (nameAndEnvironmentBelongToAnotherService) {
            throw new IllegalArgumentException(
                    "A monitored service with this name and environment already exists");
        }

        monitoredService.setName(request.name());
        monitoredService.setBaseUrl(request.baseUrl());
        monitoredService.setDescription(request.description());
        monitoredService.setEnvironment(request.environment());
        return monitoredServiceRepository.save(monitoredService);
    }

    public MonitoredService setEnabled(Long id, boolean enabled) {
        MonitoredService monitoredService = getById(id);
        monitoredService.setEnabled(enabled);
        return monitoredServiceRepository.save(monitoredService);
    }

    public List<MonitoredService> getAll() {
        return monitoredServiceRepository.findAll();
    }
}
