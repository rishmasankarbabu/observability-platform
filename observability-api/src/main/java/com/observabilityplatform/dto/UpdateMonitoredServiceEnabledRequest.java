package com.observabilityplatform.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateMonitoredServiceEnabledRequest(
        @NotNull
        Boolean enabled
) {
}
