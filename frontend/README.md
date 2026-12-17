# Frontend

The planned frontend is a browser-based observability dashboard built with
**React** and **TypeScript**. It will consume the backend API and present
application-level observability information without connecting directly to
PostgreSQL, Prometheus, or Tempo.

## Planned responsibilities

- Provide the user interface for the portfolio project.
- Fetch platform data from the observability API.
- Keep presentation and API integration separate from backend persistence and
  telemetry collection.

No frontend source files, package manifest, build configuration, or test setup
have been added yet. Those will be defined when frontend implementation begins.