package com.observabilityplatform.dto;

import com.observabilityplatform.enums.ServiceEnvironment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record UpdateMonitoredServiceRequest(
        @NotBlank
        @Size(max = 100)
        String name,

        @NotBlank
        @Size(max = 500)
        @URL
        String baseUrl,

        @Size(max = 500)
        String description,

        @NotNull
        ServiceEnvironment environment
) {
}
