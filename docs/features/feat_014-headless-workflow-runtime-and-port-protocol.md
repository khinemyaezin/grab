# Feature: Standalone Headless Workflow Service & Contracts

> **System Design:** [Workflow Orchestration & Durable Saga Runtime System Design](../system-design/004-workflow_orchestration_system_design.md)

---

## 1. What & Why

### What does this feature do?

This feature establishes the standalone headless `workflow-service` (`com.grab.service.workflow`) alongside its API-only contract modules (`workflow-http-contract` and `workflow-event-contract`). It exposes internal HTTP adapters under `/internal/v1/workflows/...`, routes operations through service-scoped CQRS buses (`workflowCommandBus` and `workflowQueryBus`), demarcates transactions with `@WorkflowTransactional` / `@WorkflowReadTransactional`, publishes task dispatches via `OutboxModule` + Redpanda, consumes task outcomes via `WorkflowTaskOutcomeEventListener`, and polls due timers via `WorkflowTimerWorker`.

### Why is it needed?

Previously, workflow orchestration was coupled to the monolith's `app` module and web controllers. Extracting `workflow-service` into an independently deployable headless service with dedicated `workflowsDataSource`, `workflowsFlyway`, and `workflowsTransactionManager` isolates workflow persistence and worker throughput from BFFs and domain services while enforcing strict CQRS and hexagonal boundaries.

### What's in scope / out of scope?

| In Scope | Out of Scope |
|:---------|:-------------|
| Internal HTTP adapters under `/internal/v1/workflows` using `workflow-http-contract` records | Public BFF REST controllers or Spring HATEOAS in `workflow-service` |
| Scoped `workflowCommandBus` and `workflowQueryBus` beans (`WorkflowBusConfig`) | Cross-calling between `workflowCommandBus` and `workflowQueryBus` |
| CQRS handlers demarcated with `@WorkflowTransactional` / `@WorkflowReadTransactional` and `@WorkflowConcurrencyRetryable` | Demarcating `@Transactional` on HTTP adapters, mappers, or external callers |
| Transactional outbox (`OutboxModule`) + Redpanda event contracts (`workflow.task.dispatched`, `workflow.task.outcome`) | Direct synchronous cross-service database access or broker writes outside local TX |
| Background timer worker (`WorkflowTimerWorker`) using `@CompetingWorkerJob` and ShedLock singleton jobs (`OutboxModule`, `WorkflowRetentionCleaner`) | External distributed job schedulers (e.g., Quartz, Kubernetes CronJobs) |
| Inbound outcome event listener (`WorkflowTaskOutcomeEventListener`) dispatching `AcceptWorkflowSignalCommand` | Direct bean dependencies on `com.grab.app.*` or other service internal packages |

---

## 2. Acceptance Criteria

> This feature is **done** when all criteria below pass. Each criterion is strictly testable.

| # | Criteria | How to Verify |
|:--|:---------|:--------------|
| AC-1 | `workflow-service` **MUST NOT** depend on `com.grab.app..` or `org.springframework.hateoas..`, and Spring Web annotations **MUST** reside exclusively in `..internal.adapter.inbound.http..`. | ArchUnit test `ServiceArchitectureTest` asserting zero `app` or HATEOAS dependencies and Web annotation isolation. |
| AC-2 | Inbound HTTP, event, and scheduling adapters **MUST** inject only `workflowCommandBus` or `workflowQueryBus` (never both, and never handlers/repositories directly). | ArchUnit test `ServiceArchitectureTest` asserting scoped bus isolation. |
| AC-3 | Internal HTTP contracts in `workflow-http-contract` (`com.grab.service.contract.http.workflow`) **MUST** be immutable Java `record` types without Spring Web or persistence annotations. | Compilation and module dependency checks on `service/workflow/workflow-http-contract`. |
| AC-4 | `POST /internal/v1/workflows/start`, `POST /internal/v1/workflows/signals`, `GET /internal/v1/workflows/executions/{executionId}`, and `GET /internal/v1/workflows/executions/{executionId}/nodes` **MUST** map via single-operation MapStruct mappers and return `ProblemDetail` errors via `InternalHttpExceptionHandler`. | `WorkflowRuntimeHttpAdapterTest` verifying HTTP endpoints, mapping, and error responses. |
| AC-5 | `OutboxWorkflowDispatchPublisher` **MUST** persist `WorkflowTaskDispatchEvent` into `workflow_outbox_events` inside the command transaction, and `WorkflowRedpandaEventContractsConfig` **MUST** register v1 contracts for `workflow.task.dispatched` and `workflow.task.outcome`. | `WorkflowRedpandaWiringTest` and `WorkflowConfigurationTest` verifying Redpanda contract registration and outbox wiring. |
| AC-6 | `WorkflowTaskOutcomeEventListener` **MUST** consume `WorkflowTaskOutcomeEvent` and dispatch `AcceptWorkflowSignalCommand` to `workflowCommandBus`. | Event listener and runtime integration tests verifying outcome correlation and state advancement. |
| AC-7 | `WorkflowTimerWorker` **MUST** poll due timers via `ClaimDueWorkflowTimerCommand` and `ProcessWorkflowTimerCommand` on `workflowCommandBus` when `workflow.workers-enabled=true`. | Scheduling/unit tests and `ServiceArchitectureTest` verifying `@CompetingWorkerJob` and bus usage. |

---

## 3. Solution Design

### How does this feature work?

> Callers invoke `workflow-service` over `/internal/v1/workflows/...` using `workflow-http-contract` records. Inbound HTTP adapters map requests via single-operation MapStruct mappers and dispatch commands/queries to `workflowCommandBus` or `workflowQueryBus`. Command handlers execute under `@WorkflowTransactional`, advancing `DefaultWorkflowRuntime` and writing `WorkflowTaskDispatchEvent` to `workflow_outbox_events` for Redpanda delivery. Domain participants emit `WorkflowTaskOutcomeEvent`, which `WorkflowTaskOutcomeEventListener` routes back to `workflowCommandBus`.

```mermaid
flowchart LR
    Caller["Caller (BFF / Service)"] -->|"workflow-http-contract"| HttpAdapter["WorkflowRuntime*HttpAdapter"]
    HttpAdapter --> Bus["workflowCommandBus / workflowQueryBus"]
    Bus --> Handler["CQRS Handler\n(@WorkflowTransactional)"]
    Handler --> Runtime["DefaultWorkflowRuntime"]
    Runtime --> Outbox["OutboxModule\n(workflow_outbox_events)"]
    Outbox -->|"Redpanda"| Event["WorkflowTaskOutcomeEvent"]
    Event --> Listener["WorkflowTaskOutcomeEventListener"]
    Listener --> Bus
```

### Key Design Decisions

| Decision | Choice | Rationale |
|:---------|:-------|:----------|
| **Standalone Headless Service** | `service/workflow/workflow-service` | Isolates connection pools, schema migrations, and worker scaling from BFFs and domain services. |
| **Internal HTTP Contract Module** | `service/workflow/workflow-http-contract` | Provides an API-only record boundary for internal synchronous callers with zero Spring/JPA coupling. |
| **Service-Scoped CQRS Buses** | `workflowCommandBus` / `workflowQueryBus` | Prevents handler collisions and strictly separates read and write execution paths. |
| **Outbox + Redpanda Eventing** | `WorkflowRedpandaEventContractsConfig` | Guarantees atomic task dispatch and asynchronous participant outcome ingestion without 2PC. |

---

## 4. Implementation Specifications

> Technical blueprints and files for this feature:

### Internal HTTP Contracts & Adapters
- HTTP Contract Records: [StartWorkflowHttpRequest.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/service/workflow/workflow-http-contract/src/main/java/com/grab/service/contract/http/workflow/StartWorkflowHttpRequest.java), [AcceptWorkflowSignalHttpRequest.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/service/workflow/workflow-http-contract/src/main/java/com/grab/service/contract/http/workflow/AcceptWorkflowSignalHttpRequest.java), [WorkflowRuntimeHttpResponse.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/service/workflow/workflow-http-contract/src/main/java/com/grab/service/contract/http/workflow/WorkflowRuntimeHttpResponse.java)
- HTTP Adapters: [WorkflowRuntimeCommandHttpAdapter.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/service/workflow/workflow-service/src/main/java/com/grab/service/workflow/internal/adapter/inbound/http/WorkflowRuntimeCommandHttpAdapter.java), [WorkflowRuntimeQueryHttpAdapter.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/service/workflow/workflow-service/src/main/java/com/grab/service/workflow/internal/adapter/inbound/http/WorkflowRuntimeQueryHttpAdapter.java), [WorkflowRuntimeSignalHttpAdapter.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/service/workflow/workflow-service/src/main/java/com/grab/service/workflow/internal/adapter/inbound/http/WorkflowRuntimeSignalHttpAdapter.java)

### Event, Scheduling & Bus Wiring
- Outcome Event Listener: [WorkflowTaskOutcomeEventListener.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/service/workflow/workflow-service/src/main/java/com/grab/service/workflow/internal/adapter/inbound/event/WorkflowTaskOutcomeEventListener.java)
- Background Timer Worker: [WorkflowTimerWorker.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/service/workflow/workflow-service/src/main/java/com/grab/service/workflow/internal/adapter/inbound/scheduling/WorkflowTimerWorker.java)
- Bus & Redpanda Config: [WorkflowBusConfig.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/service/workflow/workflow-service/src/main/java/com/grab/service/workflow/internal/config/WorkflowBusConfig.java), [WorkflowRedpandaEventContractsConfig.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/service/workflow/workflow-service/src/main/java/com/grab/service/workflow/internal/config/WorkflowRedpandaEventContractsConfig.java)
- Service Architecture Tests: [ServiceArchitectureTest.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/service/workflow/workflow-service/src/test/java/com/grab/service/workflow/ServiceArchitectureTest.java)

### Tech Specs (Technology Decisions & Rules)
- Dedicated Runtime Tech Spec: [Workflow Headless Runtime & Protocol Tech Spec](../spec/system/workflow-headless-runtime-and-protocol-tech-spec.md)
- Platform Communication Tech Spec: [Workflow Service Communication Protocol Tech Spec](../spec/system/workflow-service-communication-protocol-tech-spec.md)
- Core Primitives Tech Spec (`io.workflow.domain.core`): [Workflow Core Primitives, Statuses & Retry Policies](../spec/system/workflow-domain-core-primitives-tech-spec.md)
- Definition DSL Tech Spec (`io.workflow.domain.definition`): [Workflow Definition DSL, Nodes & Graph Validation](../spec/system/workflow-domain-definition-dsl-tech-spec.md)
- Transition Engine Tech Spec (`io.workflow.domain.engine`): [Workflow Deterministic Transition Engine & Compensation Planner](../spec/system/workflow-domain-engine-tech-spec.md)
- Runtime & SPI Tech Spec (`io.workflow.domain.runtime`): [Workflow Runtime Coordinator, Registry & SPI Ports](../spec/system/workflow-domain-runtime-spi-tech-spec.md)
