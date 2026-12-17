# GitHub Copilot Instructions

## 1. Project Overview

This repository contains an Observability Platform designed to monitor applications and provide centralized visibility into application health, metrics, distributed traces, and alerts.

The platform is built using Java, Spring Boot, PostgreSQL, OpenTelemetry, Prometheus, Grafana, Tempo, Docker, and React.

The primary goals are:
- Centralized application and service registration.
- Application health monitoring and availability tracking.
- Metrics collection and visualization.
- Distributed tracing.
- Metric-based alerting and notifications.
- A user-friendly observability dashboard.

Build the application incrementally, maintaining clean architecture, maintainability, testability, and production-oriented engineering practices.

## 2. Project Architecture

The repository is a Maven multi-module project.

### Modules and responsibilities

**observability-api**
- Main backend application.
- Java 17 and Spring Boot.
- Owns platform business logic and REST APIs.
- Manages registered applications and their metadata.
- Owns health-check scheduling and service-health calculation.
- Communicates with PostgreSQL.
- Queries Prometheus and Tempo APIs when required.
- Exposes application metrics and health through Spring Boot Actuator.

**sample-service**
- An independent Spring Boot application.
- Acts as an example monitored application.
- Generates application metrics and distributed traces.
- Must not contain observability-platform business logic.
- Must not connect directly to the platform PostgreSQL database.

**frontend**
- React and TypeScript application.
- Provides the user interface and observability dashboard.
- Communicates with observability-api through REST APIs.
- Must not communicate directly with PostgreSQL, Prometheus, or Tempo.

**docker**
- Contains configuration for OpenTelemetry Collector, Prometheus, Grafana, Tempo, and Alertmanager.
- Infrastructure configuration must remain separate from application business logic.

**docs**
- Contains architecture, design decisions, and local development documentation.
- Keep documentation updated when architecture or setup instructions change.

## 3. Technology Stack

Use the following technology choices unless explicitly instructed otherwise.

| Technology | Standard |
|---|---|
| Java | 17 |
| Spring Boot | 3.5.16 (existing project version) |
| Build | Maven multi-module |
| Database | PostgreSQL 16 |
| Persistence | Spring Data JPA / Hibernate |
| Database migrations | Flyway |
| API | REST |
| Application metrics | Micrometer / Prometheus |
| Distributed tracing | OpenTelemetry |
| Trace storage | Grafana Tempo |
| Metrics storage | Prometheus |
| Dashboards | Grafana |
| Alert routing | Alertmanager |
| Frontend | React + TypeScript |
| Containerization | Docker Compose |

Do not upgrade framework or dependency versions without explicit approval.

## 4. Java Coding Standards

Follow modern Java 17 conventions.

- Use meaningful class, method, and variable names.
- Follow standard Java naming conventions.
- Prefer constructor-based dependency injection.
- Keep classes focused on a single responsibility.
- Avoid unnecessarily large classes and methods.
- Use interfaces and abstractions where they provide meaningful value.
- Use Java enums for fixed sets of domain values.
- Prefer `Instant` for timestamps that represent absolute points in time.
- Use `BigDecimal` for monetary values if applicable.
- Avoid unnecessary static utility classes.
- Avoid field injection using `@Autowired`.
- Do not use Lombok unless explicitly approved.
- Avoid premature abstractions and overengineering.
- Do not introduce reactive programming unless there is a clear requirement.

## 5. Backend Package Structure

Keep Java code inside the existing `observability-api` source root and follow the existing root package.

Use the following logical package structure where appropriate:

- `config` – application configuration.
- `controller` – REST controllers.
- `service` – business logic.
- `repository` – database access.
- `entity` – JPA entities.
- `dto` – API request and response objects.
- `enums` – domain enumerations.
- `exception` – custom exceptions and global exception handling.
- `client` – external service integrations.
- `scheduler` – scheduled health checks and background tasks.

Do not create duplicate root packages or Java source directories outside the Maven module structure.

Keep the application entry point in its existing package.

## 6. Architecture and Separation of Responsibilities

Follow layered architecture:

Controller → Service → Repository → Database

Responsibilities:

**Controller**
- Handle HTTP requests and responses.
- Perform request-level validation.
- Delegate business operations to services.
- Avoid business logic and database access.

**Service**
- Contain business rules and orchestration.
- Coordinate repository and external client operations.
- Apply appropriate transaction boundaries.

**Repository**
- Handle database persistence and retrieval.
- Use Spring Data JPA where appropriate.
- Avoid embedding business logic in repository methods.

**Entity**
- Represent database persistence models.
- Avoid exposing JPA entities directly through REST APIs.

**DTO**
- Define API request and response contracts.
- Do not expose internal database implementation details.

Do not bypass application layers without a justified architectural reason.

## 7. Database and Persistence Rules

PostgreSQL is the source of truth for platform application state.

- Use Spring Data JPA for persistence.
- Use Flyway for all database schema changes.
- Use versioned SQL migrations.
- Never rely on Hibernate to automatically create or update the production schema.
- Keep `spring.jpa.hibernate.ddl-auto=validate`.
- Use appropriate primary keys, foreign keys, indexes, and unique constraints.
- Define database constraints for important integrity rules.
- Use explicit column names and sensible column lengths