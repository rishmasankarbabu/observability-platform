package com.observabilityplatform.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.observabilityplatform.dto.CreateMonitoredServiceRequest;
import com.observabilityplatform.dto.UpdateMonitoredServiceEnabledRequest;
import com.observabilityplatform.dto.UpdateMonitoredServiceRequest;
import com.observabilityplatform.entity.MonitoredService;
import com.observabilityplatform.entity.ServiceHealthCheck;
import com.observabilityplatform.enums.HealthCheckStatus;
import com.observabilityplatform.enums.ServiceEnvironment;
import com.observabilityplatform.repository.MonitoredServiceRepository;
import com.observabilityplatform.repository.ServiceHealthCheckRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MonitoredServiceControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MonitoredServiceRepository monitoredServiceRepository;

    @Autowired
    private ServiceHealthCheckRepository serviceHealthCheckRepository;

    @Test
    void postCreatesServiceAndReturnsLocationAndResponseDto() throws Exception {
        String name = uniqueName();
        MvcResult result = mockMvc.perform(post("/api/v1/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(name, ServiceEnvironment.DEV)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.baseUrl").value("https://service.example"))
                .andExpect(jsonPath("$.description").value("Integration test service"))
                .andExpect(jsonPath("$.environment").value("DEV"))
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty())
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        URI location = URI.create(result.getResponse().getHeader("Location"));
        assertThat(location.getPath()).isEqualTo("/api/v1/services/" + response.get("id").asLong());
    }

    @Test
    void postReturnsConflictForDuplicateNameAndEnvironment() throws Exception {
        String name = uniqueName();
        String request = requestJson(name, ServiceEnvironment.DEV);
        mockMvc.perform(post("/api/v1/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value(
                        "A monitored service with this name and environment already exists."))
                .andExpect(jsonPath("$.path").value("/api/v1/services"));
    }

    @Test
    void postReturnsValidationDetailsForMissingFieldsAndInvalidUrl() throws Exception {
        mockMvc.perform(post("/api/v1/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "baseUrl": "not-a-url"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.allOf(
                        org.hamcrest.Matchers.containsString("name"),
                        org.hamcrest.Matchers.containsString("baseUrl"),
                        org.hamcrest.Matchers.containsString("environment")
                )))
                .andExpect(jsonPath("$.path").value("/api/v1/services"));
    }

    @Test
    void getAllReturnsResponseDtos() throws Exception {
        String name = uniqueName();
        mockMvc.perform(post("/api/v1/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(name, ServiceEnvironment.QA)))
                .andExpect(status().isCreated());

        MvcResult result = mockMvc.perform(get("/api/v1/services"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode services = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(services.isArray()).isTrue();
        assertThat(containsService(services, name, "QA")).isTrue();
    }

    @Test
    void getByIdReturnsExistingServiceAndNotFoundForMissingId() throws Exception {
        String name = uniqueName();
        MvcResult created = mockMvc.perform(post("/api/v1/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(name, ServiceEnvironment.PROD)))
                .andExpect(status().isCreated())
                .andReturn();
        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/v1/services/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.environment").value("PROD"));

        mockMvc.perform(get("/api/v1/services/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value("/api/v1/services/" + Long.MAX_VALUE));
    }

    @Test
    void getHealthReturnsHealthyAndLatestCheckDetails() throws Exception {
        String name = uniqueName();
        long id = createService(name, ServiceEnvironment.DEV);
        Instant latestCheckedAt = saveHealthChecks(id, HealthCheckStatus.UP, HealthCheckStatus.DOWN);

        mockMvc.perform(get("/api/v1/services/{id}/health", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serviceId").value(id))
                .andExpect(jsonPath("$.serviceName").value(name))
                .andExpect(jsonPath("$.environment").value("DEV"))
                .andExpect(jsonPath("$.healthStatus").value("HEALTHY"))
                .andExpect(jsonPath("$.latestHealthCheckTimestamp").value(latestCheckedAt.toString()))
                .andExpect(jsonPath("$.latestResponseTimeMs").value(100))
                .andExpect(jsonPath("$.consecutiveFailureCount").value(0));
    }

    @Test
    void getHealthReturnsDegradedForConsecutiveFailures() throws Exception {
        long id = createService(uniqueName(), ServiceEnvironment.QA);
        saveHealthChecks(id, HealthCheckStatus.DOWN, HealthCheckStatus.DOWN, HealthCheckStatus.UP);

        mockMvc.perform(get("/api/v1/services/{id}/health", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.healthStatus").value("DEGRADED"))
                .andExpect(jsonPath("$.consecutiveFailureCount").value(2));
    }

    @Test
    void getHealthReturnsDownForThreeConsecutiveFailures() throws Exception {
        long id = createService(uniqueName(), ServiceEnvironment.PROD);
        saveHealthChecks(id, HealthCheckStatus.DOWN, HealthCheckStatus.DOWN, HealthCheckStatus.DOWN);

        mockMvc.perform(get("/api/v1/services/{id}/health", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.healthStatus").value("DOWN"))
                .andExpect(jsonPath("$.consecutiveFailureCount").value(3));
    }

    @Test
    void getHealthReturnsUnknownWhenNoRecentChecksExist() throws Exception {
        String name = uniqueName();
        long id = createService(name, ServiceEnvironment.DEV);

        mockMvc.perform(get("/api/v1/services/{id}/health", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serviceId").value(id))
                .andExpect(jsonPath("$.serviceName").value(name))
                .andExpect(jsonPath("$.environment").value("DEV"))
                .andExpect(jsonPath("$.healthStatus").value("UNKNOWN"))
                .andExpect(jsonPath("$.latestHealthCheckTimestamp").value(
                        org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.latestResponseTimeMs").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.consecutiveFailureCount").value(0));
    }

    @Test
    void getHealthReturnsNotFoundForMissingServiceId() throws Exception {
        mockMvc.perform(get("/api/v1/services/{id}/health", Long.MAX_VALUE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value(
                        "/api/v1/services/" + Long.MAX_VALUE + "/health"));
    }

    @Test
    void sameNameCanBeRegisteredInDifferentEnvironments() throws Exception {
        String name = uniqueName();

        mockMvc.perform(post("/api/v1/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(name, ServiceEnvironment.DEV)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.environment").value("DEV"));

        mockMvc.perform(post("/api/v1/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(name, ServiceEnvironment.QA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.environment").value("QA"));
    }

    @Test
    void putUpdatesServiceAndReturnsResponseDto() throws Exception {
        String originalName = uniqueName();
        long id = createService(originalName, ServiceEnvironment.DEV);
        String updatedName = uniqueName();

        mockMvc.perform(put("/api/v1/services/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequestJson(
                                updatedName,
                                "https://updated-service.example",
                                "Updated integration test service",
                                ServiceEnvironment.QA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value(updatedName))
                .andExpect(jsonPath("$.baseUrl").value("https://updated-service.example"))
                .andExpect(jsonPath("$.description").value("Updated integration test service"))
                .andExpect(jsonPath("$.environment").value("QA"))
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
    }

    @Test
    void putReturnsNotFoundForMissingServiceId() throws Exception {
        mockMvc.perform(put("/api/v1/services/{id}", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequestJson(
                                uniqueName(),
                                "https://service.example",
                                null,
                                ServiceEnvironment.DEV)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value("/api/v1/services/" + Long.MAX_VALUE));
    }

    @Test
    void putReturnsConflictWhenCombinationBelongsToAnotherService() throws Exception {
        long serviceId = createService(uniqueName(), ServiceEnvironment.DEV);
        String conflictingName = uniqueName();
        createService(conflictingName, ServiceEnvironment.QA);

        mockMvc.perform(put("/api/v1/services/{id}", serviceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequestJson(
                                conflictingName,
                                "https://conflicting-service.example",
                                null,
                                ServiceEnvironment.QA)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value(
                        "A monitored service with this name and environment already exists."))
                .andExpect(jsonPath("$.path").value("/api/v1/services/" + serviceId));
    }

    @Test
    void putReturnsValidationDetailsForInvalidRequestBody() throws Exception {
        mockMvc.perform(put("/api/v1/services/{id}", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "baseUrl": "not-a-url"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.allOf(
                        org.hamcrest.Matchers.containsString("name"),
                        org.hamcrest.Matchers.containsString("baseUrl"),
                        org.hamcrest.Matchers.containsString("environment")
                )))
                .andExpect(jsonPath("$.path").value("/api/v1/services/" + Long.MAX_VALUE));
    }

    @Test
    void putAllowsKeepingExistingNameAndEnvironment() throws Exception {
        String name = uniqueName();
        long id = createService(name, ServiceEnvironment.DEV);

        mockMvc.perform(put("/api/v1/services/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequestJson(
                                name,
                                "https://updated-service.example",
                                "Updated without changing name or environment",
                                ServiceEnvironment.DEV)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.environment").value("DEV"))
                .andExpect(jsonPath("$.baseUrl").value("https://updated-service.example"));
    }

    @Test
    void patchEnablesService() throws Exception {
        long id = createService(uniqueName(), ServiceEnvironment.DEV);
        mockMvc.perform(patch("/api/v1/services/{id}/enabled", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(enabledRequestJson(false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        mockMvc.perform(patch("/api/v1/services/{id}/enabled", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(enabledRequestJson(true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.enabled").value(true));
    }

    @Test
    void patchDisablesService() throws Exception {
        long id = createService(uniqueName(), ServiceEnvironment.QA);

        mockMvc.perform(patch("/api/v1/services/{id}/enabled", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(enabledRequestJson(false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.enabled").value(false));
    }

    @Test
    void patchReturnsNotFoundForMissingServiceId() throws Exception {
        mockMvc.perform(patch("/api/v1/services/{id}/enabled", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(enabledRequestJson(false)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value(
                        "/api/v1/services/" + Long.MAX_VALUE + "/enabled"));
    }

    @Test
    void patchChangesOnlyEnabledState() throws Exception {
        String name = uniqueName();
        long id = createService(name, ServiceEnvironment.PROD);

        mockMvc.perform(patch("/api/v1/services/{id}/enabled", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(enabledRequestJson(false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.baseUrl").value("https://service.example"))
                .andExpect(jsonPath("$.description").value("Integration test service"))
                .andExpect(jsonPath("$.environment").value("PROD"))
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
    }

    private long createService(String name, ServiceEnvironment environment) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson(name, environment)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private Instant saveHealthChecks(long serviceId, HealthCheckStatus... statuses) {
        MonitoredService monitoredService = monitoredServiceRepository.findById(serviceId).orElseThrow();
        Instant latestCheckedAt = Instant.now().truncatedTo(ChronoUnit.MICROS).minusSeconds(10);
        for (int index = 0; index < statuses.length; index++) {
            serviceHealthCheckRepository.saveAndFlush(new ServiceHealthCheck(
                    monitoredService,
                    statuses[index],
                    100L + index,
                    latestCheckedAt.minusSeconds(index * 10L),
                    null
            ));
        }
        return latestCheckedAt;
    }

    private String updateRequestJson(
            String name, String baseUrl, String description, ServiceEnvironment environment) throws Exception {
        return objectMapper.writeValueAsString(
                new UpdateMonitoredServiceRequest(name, baseUrl, description, environment));
    }

    private String enabledRequestJson(boolean enabled) throws Exception {
        return objectMapper.writeValueAsString(new UpdateMonitoredServiceEnabledRequest(enabled));
    }

    private String requestJson(String name, ServiceEnvironment environment) throws Exception {
        return objectMapper.writeValueAsString(new CreateMonitoredServiceRequest(
                name,
                "https://service.example",
                "Integration test service",
                environment
        ));
    }

    private static String uniqueName() {
        return "registry-it-" + UUID.randomUUID();
    }

    private static boolean containsService(JsonNode services, String name, String environment) {
        for (JsonNode service : services) {
            if (name.equals(service.path("name").asText())
                    && environment.equals(service.path("environment").asText())) {
                return service.has("id")
                        && service.has("baseUrl")
                        && service.has("enabled")
                        && service.has("createdAt")
                        && service.has("updatedAt");
            }
        }
        return false;
    }
}
