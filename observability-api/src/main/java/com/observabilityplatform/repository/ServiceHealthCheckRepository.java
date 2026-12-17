package com.observabilityplatform.repository;

import com.observabilityplatform.entity.ServiceHealthCheck;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface ServiceHealthCheckRepository extends JpaRepository<ServiceHealthCheck, Long> {

    List<ServiceHealthCheck> findByMonitoredService_IdAndCheckedAtGreaterThanEqualOrderByCheckedAtDescIdDesc(
            Long monitoredServiceId,
            Instant checkedAt
    );
}
