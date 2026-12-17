package com.observabilityplatform.entity;

import com.observabilityplatform.enums.HealthCheckStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "service_health_checks")
public class ServiceHealthCheck {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "monitored_service_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_service_health_checks_monitored_service")
    )
    private MonitoredService monitoredService;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private HealthCheckStatus status;

    @Column(name = "response_time_ms")
    private Long responseTimeMs;

    @Column(name = "checked_at", nullable = false)
    private Instant checkedAt;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    public ServiceHealthCheck() {
    }

    public ServiceHealthCheck(
            MonitoredService monitoredService,
            HealthCheckStatus status,
            Long responseTimeMs,
            Instant checkedAt,
            String errorMessage) {
        this.monitoredService = Objects.requireNonNull(monitoredService, "monitoredService is required");
        this.status = Objects.requireNonNull(status, "status is required");
        this.responseTimeMs = responseTimeMs;
        this.checkedAt = Objects.requireNonNull(checkedAt, "checkedAt is required");
        this.errorMessage = errorMessage;
    }

    public Long getId() {
        return id;
    }

    public MonitoredService getMonitoredService() {
        return monitoredService;
    }

    public HealthCheckStatus getStatus() {
        return status;
    }

    public Long getResponseTimeMs() {
        return responseTimeMs;
    }

    public Instant getCheckedAt() {
        return checkedAt;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
