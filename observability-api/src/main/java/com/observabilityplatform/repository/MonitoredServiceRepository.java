package com.observabilityplatform.repository;

import com.observabilityplatform.entity.MonitoredService;
import com.observabilityplatform.enums.ServiceEnvironment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MonitoredServiceRepository extends JpaRepository<MonitoredService, Long> {

    Optional<MonitoredService> findByNameAndEnvironment(String name, ServiceEnvironment environment);

    boolean existsByNameAndEnvironment(String name, ServiceEnvironment environment);

    List<MonitoredService> findAllByEnabledTrue();
}
