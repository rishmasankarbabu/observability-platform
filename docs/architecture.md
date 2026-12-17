# Architecture

## Component overview

```mermaid
flowchart LR
    Browser[Browser]
    Frontend[React + TypeScript frontend]

    subgraph Platform["Observability platform"]
        API[Observability API<br/>Java 17 · Spring Boot 3.5.16]
        Checker[Periodic health-check scheduler]
        Health["API-owned health calculation<br/>HEALTHY · DEGRADED · DOWN"]
        PostgreSQL[(PostgreSQL<br/>registered applications · health-check results and timestamps<br/>platform-managed alert-rule configuration)]
        RuleManagement[Platform alert-rule management]
        RuleProvisioner["Future rule translation<br/>managed configuration to Prometheus rule files"]

        API --> Checker
        Checker -- store results and timestamps --> PostgreSQL
        PostgreSQL -- registered application targets --> Checker
        PostgreSQL -- check history --> Health
        Health --> API
        API --> RuleManagement
        RuleManagement -- store and retrieve rules --> PostgreSQL
        PostgreSQL -. future provisioning .-> RuleProvisioner
    end

    Sample[Sample service<br/>Java 17 · Spring Boot 3.5.16]
    subgraph Collector["OpenTelemetry Collector"]
        TraceReceiver["OTLP trace receiver<br/>gRPC :4317 · HTTP :4318"]
        MetricsReceiver["Metrics receiver<br/>explicitly configured sources"]
        MetricsPipeline[Metrics pipeline]
        CollectorExporter["Prometheus exporter<br/>:8889/metrics"]
        MetricsReceiver --> MetricsPipeline --> CollectorExporter
    end
    Prometheus["Prometheus<br/>scrapes metrics · evaluates metric alert rules"]
    StaticRules["Static Prometheus rule files<br/>initial infrastructure milestone"]
    Alertmanager[Alertmanager<br/>groups and routes alerts]
    Notifications[Alert notification destinations]
    Tempo[Grafana Tempo]
    Grafana[Grafana]

    Browser --> Frontend
    Frontend --> API

    Checker -- periodic health checks --> Sample
    Sample -- health-check response --> Checker
    API -. query latency and error-rate metrics .-> Prometheus

    API -. traces over OTLP .-> TraceReceiver
    Sample -. traces over OTLP .-> TraceReceiver
    TraceReceiver -- traces over OTLP --> Tempo

    Prometheus -- scrape :8889/metrics --> CollectorExporter
    Prometheus -- scrape /actuator/prometheus --> API
    Prometheus -- scrape /actuator/prometheus --> Sample

    StaticRules --> Prometheus
    RuleProvisioner -. future provisioned rules .-> Prometheus
    Prometheus -- firing alerts --> Alertmanager
    Alertmanager --> Notifications

    Grafana --> Prometheus
    Grafana --> Tempo
```

This diagram describes the intended system; Docker and application
configuration have not yet been implemented.

## Service health and alerting

The Observability API periodically checks the health endpoints of registered
applications. It stores each check result and timestamp in PostgreSQL.
Availability is derived from successful and failed checks over a defined
rolling time window; the window duration remains to be selected. The API also
queries Prometheus for performance indicators such as latency and error rate.
It combines availability, health-check results, and performance indicators to
derive `HEALTHY`, `DEGRADED`, or `DOWN`.

Prometheus separately evaluates metric-based alert rules. Alertmanager groups
and routes firing alerts to notification destinations. Alert evaluation and
notification routing do not calculate or override the API's service-health
status.

## Telemetry flow

- Applications export traces to the OpenTelemetry Collector over OTLP:
  gRPC uses port `4317`; HTTP uses port `4318`. The Collector exports traces to
  Grafana Tempo using OTLP.
- The Collector has a separate metrics receiver, metrics pipeline, and
  Prometheus exporter endpoint on port `8889`. Metrics are exposed at
  `:8889/metrics` for Prometheus to scrape. Only sources explicitly connected
  to this pipeline will use it.
- In the initial design, application metrics are scraped directly by
  Prometheus from each Spring Boot Actuator Prometheus endpoint
  (`/actuator/prometheus`). Application metrics are not assumed to be sent to
  the Collector over OTLP.
- Prometheus evaluates metric-based alert rules and sends firing alerts to
  Alertmanager. Alertmanager handles grouping and routing; it is separate from
  the API health-calculation responsibility.
- Grafana visualizes data from Prometheus and Tempo; it is not the telemetry
  store.

## Alert-rule configuration

PostgreSQL stores platform-managed alert-rule configuration owned by the
Observability API. The API does not evaluate these rules. In the initial
infrastructure milestone, Prometheus can load static rule files. A future
provisioning step will translate platform-managed rules stored in PostgreSQL
into Prometheus rule configuration for Prometheus to load and evaluate.

## Architectural decisions

### Separate API and sample service

The API owns platform functionality, including service-health calculation.
The sample service provides an independently observable workload. They are
separate Maven modules and neither shares platform-health or alert-evaluation
responsibility with the other.

### PostgreSQL stores platform state only

PostgreSQL is owned by the Observability API and stores platform state,
including registered applications, health-check results with timestamps, and
platform-managed alert-rule configuration. It is not a telemetry store, and
the sample service does not connect to it. Metrics and traces remain in
Prometheus and Tempo, respectively.

### OpenTelemetry for traces

OpenTelemetry instrumentation and OTLP provide a common trace path from both
applications through the Collector to Tempo. OTLP receiver ports are `4317`
(gRPC) and `4318` (HTTP).

### Prometheus for scraping and alert evaluation

Prometheus scrapes the Collector's configured metrics pipeline exporter on
port `8889` and the Spring Boot Actuator metrics endpoints directly. It
evaluates metric-based alert rules; Alertmanager separately groups and routes
the resulting alerts. Application metrics are not sent through the Collector
in the initial design.

### React client kept separate from backend services

The React + TypeScript frontend communicates with the API rather than coupling
directly to PostgreSQL or telemetry storage internals. This keeps the UI and
backend independently evolvable.

### Java and Spring Boot baseline

The Maven reactor uses Java 17 and Spring Boot 3.5.16. Spring Boot's published
open-source policy supports minor versions for at least 12 months. As of
December 2026, the 3.5 line is beyond that initial support period and is not
the current release line; treat this pin as a learning-project choice, not as a
current open-source-supported production baseline. Before production use,
confirm the status in the [Spring Boot supported versions and support
policy](https://github.com/spring-projects/spring-boot/wiki/Supported-Versions)
and plan an upgrade to a maintained release line, including compatibility
validation for Java, dependencies, and configuration.

### Docker Compose for local development

Docker Compose is the planned way to run the supporting infrastructure locally
with a consistent setup. Production deployment topology is outside the scope
of this initial scaffold.
