# Local development

This repository includes a local observability stack in Docker Compose and an
initial Spring Boot application skeleton in `observability-api`. The sample
service and frontend are not implemented yet, so the sample-service Prometheus
target remains down.

## Prerequisites

- Java Development Kit (JDK) 17
- Apache Maven 3.9 or later
- Docker Desktop with Docker Compose v2
- Node.js LTS and npm (for the planned frontend)
- Git

Docker Engine must be running. Docker Desktop with Docker Compose v2 provides
both on Windows and macOS.

## Configure local credentials

Create an untracked `.env` file from the local-only template:

```powershell
Copy-Item .env.example .env
```

The template values are for local development only. Change them in `.env` as
needed; `.env` is ignored by Git. Do not use these values in a deployed
environment.

## Validate the Maven project descriptors

From the repository root, validate the Maven reactor and both backend modules:

```shell
mvn validate
```

The sample-service module does not yet contain Java source files or an
executable entry point. To compile and run the API context test:

```shell
mvn clean test
```

The context test connects to PostgreSQL; ensure the local database is running
and the API's database credentials are set correctly.

## Database credentials

The API reads `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` from the process
environment. Defaults are provided for local development:

- URL: `jdbc:postgresql://localhost:5432/observability`
- Username: `observability`
- Password fallback: `local_dev_only_change_me`

The password fallback is for local development only and matches the local
`.env.example` database password. Set `DB_PASSWORD` to a secure value for any
non-local environment. Do not commit credentials.

## Run the API

With PostgreSQL running, start the API from the repository root:

```shell
mvn -pl observability-api spring-boot:run
```

The API does not create its own schema. Hibernate uses `ddl-auto: validate`,
and no SQL migration is required yet because there are no entities or
application tables. Flyway is configured and will apply migrations when they
are introduced.

Verify the exposed Actuator endpoints:

- Health: <http://localhost:8080/actuator/health>
- Prometheus metrics: <http://localhost:8080/actuator/prometheus>

## Start the local infrastructure

From the repository root:

```shell
docker compose up -d
docker compose ps
```

View service logs with `docker compose logs -f`. Stop the services with
`docker compose down`; named volumes are preserved.

## Local endpoints

| Service | Local address | Notes |
| --- | --- | --- |
| Grafana | <http://localhost:3000> | Credentials from `GRAFANA_ADMIN_USER` and `GRAFANA_ADMIN_PASSWORD` in `.env` |
| Prometheus | <http://localhost:9090> | Metrics and alert-rule UI |
| Alertmanager | <http://localhost:9093> | Local alert grouping/routing UI; no external receiver is configured |
| PostgreSQL | `localhost:5432` | Credentials and database name from `.env`; bound to loopback |
| OTLP gRPC | `localhost:4317` | OpenTelemetry Collector receiver |
| OTLP HTTP | <http://localhost:4318> | OpenTelemetry Collector receiver |
| Tempo | Not published on the host | Grafana connects to `http://tempo:3200` on the Compose network |

Prometheus scrapes the Collector exporter at `otel-collector:8889` and is
configured for the future application targets
`observability-api:8080/actuator/prometheus` and
`sample-service:8080/actuator/prometheus`. The applications are not part of
this Compose stack yet, so those two targets will be unavailable for now.
Application metrics are scraped directly from Actuator; they are not sent
through the Collector. The Collector metrics pipeline accepts OTLP metrics only
if a source is explicitly configured to send them.

## Run the planned frontend

After the React application and its package manifest are added, install its
dependencies and start its development server from `frontend/`:

```shell
npm install
npm run dev
```

The frontend scripts and ports are not defined yet; consult the frontend
package manifest when it is introduced.