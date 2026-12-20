# Workflow service deployment

Build from the repository root:

```sh
docker build -f service/workflow/workflow-service/Dockerfile -t grab-workflow-service .
cp docker/env/workflow-service.env.example docker/env/workflow-service.env
docker run --name workflow-service --network grab-services \
  --env-file docker/env/workflow-service.env grab-workflow-service
```

Set `SPRING_PROFILES_ACTIVE=prod` and supply `WORKFLOW_DB_URL` (or `WORKFLOWS_DATASOURCE_URL`), `WORKFLOW_DB_USERNAME`, and `WORKFLOW_DB_PASSWORD` through the deployment environment. Keep the real env file out of version control. The service uses a dedicated `workflow` PostgreSQL database (`workflows` schema) with one Hikari pool for workflow execution, state, and outbox tables. Flyway owns the migrations under `db/migration/workflows` and production Hibernate validates them.

The service runs headless and exposes internal HTTP endpoints under `/internal/v1/workflows`. Cross-service workflow task dispatches and outcomes are published through the transactional outbox and routed to Redpanda (`REDPANDA_ENABLED=true`, `REDPANDA_TOPIC=grab.events.v1`) or in-process Spring events when Redpanda is disabled. Local JMX exposes health and metrics. Liveness tracks application state and readiness checks the database. Logs go to console by default; for optional rolling files, set `LOGGER_FILE_ENABLED=true` and mount a writable directory at `LOGGER_FILE_PATH` for UID 1001.

## Before moving traffic

Use a dedicated database for standalone startup. Coordinate outbox and timer worker ownership so only authorized replicas poll the workflow outbox and timer tables. Persisted events and outbox tasks are published reliably via the transactional outbox.
