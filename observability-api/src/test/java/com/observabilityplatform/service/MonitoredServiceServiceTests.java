package com.observabilityplatform.service;

import com.observabilityplatform.entity.MonitoredService;
import com.observabilityplatform.dto.UpdateMonitoredServiceRequest;
import com.observabilityplatform.enums.ServiceEnvironment;
import com.observabilityplatform.repository.MonitoredServiceRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MonitoredServiceServiceTests {

    @Mock
    private MonitoredServiceRepository monitoredServiceRepository;

    @InjectMocks
    private MonitoredServiceService monitoredServiceService;

    @Test
    void registerSavesServiceWhenNameAndEnvironmentAreUnique() {
        MonitoredService monitoredService =
                new MonitoredService("Inventory", "https://inventory.example", null, ServiceEnvironment.DEV);
        when(monitoredServiceRepository.existsByNameAndEnvironment("Inventory", ServiceEnvironment.DEV))
                .thenReturn(false);
        when(monitoredServiceRepository.save(monitoredService)).thenReturn(monitoredService);

        MonitoredService saved = monitoredServiceService.register(monitoredService);

        assertEquals(monitoredService, saved);
        verify(monitoredServiceRepository).save(monitoredService);
    }

    @Test
    void registerRejectsDuplicateNameAndEnvironment() {
        MonitoredService monitoredService =
                new MonitoredService("Inventory", "https://inventory.example", null, ServiceEnvironment.DEV);
        when(monitoredServiceRepository.existsByNameAndEnvironment("Inventory", ServiceEnvironment.DEV))
                .thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> monitoredServiceService.register(monitoredService));
        verify(monitoredServiceRepository, never()).save(monitoredService);
    }

    @Test
    void getByIdReturnsMatchingService() {
        MonitoredService monitoredService =
                new MonitoredService("Inventory", "https://inventory.example", null, ServiceEnvironment.DEV);
        when(monitoredServiceRepository.findById(7L)).thenReturn(Optional.of(monitoredService));

        assertEquals(monitoredService, monitoredServiceService.getById(7L));
    }

    @Test
    void getByIdThrowsWhenServiceDoesNotExist() {
        when(monitoredServiceRepository.findById(7L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> monitoredServiceService.getById(7L));
    }

    @Test
    void getAllReturnsRepositoryResults() {
        List<MonitoredService> monitoredServices = List.of(
                new MonitoredService("Inventory", "https://inventory.example", null, ServiceEnvironment.DEV));
        when(monitoredServiceRepository.findAll()).thenReturn(monitoredServices);

        assertEquals(monitoredServices, monitoredServiceService.getAll());
    }

    @Test
    void updateChangesRequestedFieldsAndSavesExistingService() {
        Long id = 7L;
        MonitoredService existingService = existingService(id);
        UpdateMonitoredServiceRequest request = new UpdateMonitoredServiceRequest(
                "Inventory Updated",
                "https://inventory-updated.example",
                "Updated description",
                ServiceEnvironment.QA
        );
        when(monitoredServiceRepository.findByNameAndEnvironment("Inventory Updated", ServiceEnvironment.QA))
                .thenReturn(Optional.empty());
        when(monitoredServiceRepository.save(existingService)).thenReturn(existingService);

        MonitoredService updated = monitoredServiceService.update(id, request);

        assertEquals(existingService, updated);
        verify(existingService).setName("Inventory Updated");
        verify(existingService).setBaseUrl("https://inventory-updated.example");
        verify(existingService).setDescription("Updated description");
        verify(existingService).setEnvironment(ServiceEnvironment.QA);
        verify(existingService, never()).setEnabled(anyBoolean());
        verify(monitoredServiceRepository).save(existingService);
    }

    @Test
    void updateThrowsWhenServiceDoesNotExist() {
        when(monitoredServiceRepository.findById(7L)).thenReturn(Optional.empty());
        UpdateMonitoredServiceRequest request = new UpdateMonitoredServiceRequest(
                "Inventory Updated",
                "https://inventory-updated.example",
                null,
                ServiceEnvironment.QA
        );

        assertThrows(EntityNotFoundException.class, () -> monitoredServiceService.update(7L, request));
        verify(monitoredServiceRepository, never()).findByNameAndEnvironment(
                request.name(), request.environment());
        verify(monitoredServiceRepository, never()).save(any(MonitoredService.class));
    }

    @Test
    void updateRejectsNameAndEnvironmentOwnedByAnotherService() {
        Long id = 7L;
        MonitoredService existingService = existingService(id);
        when(existingService.getId()).thenReturn(id);
        MonitoredService conflictingService = mock(MonitoredService.class);
        when(conflictingService.getId()).thenReturn(8L);
        UpdateMonitoredServiceRequest request = new UpdateMonitoredServiceRequest(
                "Inventory Other",
                "https://inventory-other.example",
                null,
                ServiceEnvironment.PROD
        );
        when(monitoredServiceRepository.findByNameAndEnvironment("Inventory Other", ServiceEnvironment.PROD))
                .thenReturn(Optional.of(conflictingService));

        assertThrows(IllegalArgumentException.class, () -> monitoredServiceService.update(id, request));
        verify(existingService, never()).setName(request.name());
        verify(monitoredServiceRepository, never()).save(any(MonitoredService.class));
    }

    @Test
    void updateAllowsExistingNameAndEnvironmentCombination() {
        Long id = 7L;
        MonitoredService existingService = existingService(id);
        when(existingService.getId()).thenReturn(id);
        UpdateMonitoredServiceRequest request = new UpdateMonitoredServiceRequest(
                "Inventory",
                "https://inventory-updated.example",
                "Updated description",
                ServiceEnvironment.DEV
        );
        when(monitoredServiceRepository.findByNameAndEnvironment("Inventory", ServiceEnvironment.DEV))
                .thenReturn(Optional.of(existingService));
        when(monitoredServiceRepository.save(existingService)).thenReturn(existingService);

        MonitoredService updated = monitoredServiceService.update(id, request);

        assertEquals(existingService, updated);
        verify(existingService).setName("Inventory");
        verify(existingService).setEnvironment(ServiceEnvironment.DEV);
        verify(monitoredServiceRepository).save(existingService);
    }

    private MonitoredService existingService(Long id) {
        MonitoredService monitoredService = mock(MonitoredService.class);
        when(monitoredServiceRepository.findById(id)).thenReturn(Optional.of(monitoredService));
        return monitoredService;
    }
}
