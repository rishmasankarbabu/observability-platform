# Observability Platform

Observability Platform is a portfolio project for exploring how Java services
can expose application telemetry and how a separate web UI can present it.

## Planned stack

- **Backend:** Java 17 and Spring Boot 3.5.16
- **Persistence:** PostgreSQL
- **Telemetry:** OpenTelemetry
- **Metrics and visualization:** Prometheus and Grafana
- **Traces:** Grafana Tempo
- **Alerting:** Prometheus rules and Alertmanager
- **Frontend:** React and TypeScript
- **Local environment:** Docker Compose

## Repository layout

```text
.
├── docker-compose.yml    # Local observability stack
├── pom.xml               # Root Maven aggregator for backend services
├── docs/                 # Architecture and local-development documentation
├── docker/               # Collector, Prometheus, Tempo, Grafana and alert config
│   ├── grafana/
│   ├── alertmanager/
│   ├── otel-collector/
│   ├── prometheus/
│   └── tempo/
├── frontend/             # Planned React + TypeScript frontend
├── observability-api/    # Spring Boot API Maven module
└── sample-service/       # Spring Boot sample instrumented Maven module
```

The repository contains a local observability infrastructure scaffold and an
initial Spring Boot application skeleton. The sample service and frontend are
not implemented, and production deployment configuration has not been added.

Build or validate both backend modules from the repository root with Maven.
See [Local development](docs/local-development.md) for the command.

## Getting started

See [Local development](docs/local-development.md) for prerequisites and the
planned startup workflow. The architecture and design rationale are in
[Architecture](docs/architecture.md).