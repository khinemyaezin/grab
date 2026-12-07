# Tech Spec: Workflow Headless Runtime & Service Protocol

- **Summary:** Standalone headless CQRS service (`workflow-service`) exposing `/internal/v1/workflows/...` HTTP contract adapters, service-scoped CQRS bus isolation, and Redpanda-backed Transactional Outbox task dispatch.
- **Type:** Architecture Pattern
- **Feature Spec:** [Standalone Headless Workflow Service & Contracts](../../features/feat_014-headless-workflow-runtime-and-port-protocol.md)

---

## 1. Problem & Decision

### What breaks without this?

If public BFF controllers or HATEOAS presentation logic are co-located inside workflow orchestration, web routing and security concerns pollute saga execution and block independent scaling. Without service-scoped CQRS buses, isolated `workflows` datasource/transaction boundaries, and API-only HTTP contracts, commands leak across domains and transactions span multiple schemas.

### Decision

| Option | Decision | Why |
|:-------|:---------|:----|
| **Standalone Headless Service + `workflow-http-contract`** | **Adopted** | Isolates workflow state, connection pools, and timer workers in `workflow-service` while exposing clean `/internal/v1/workflows/...` immutable record contracts to internal callers. |
| **Public BFF / HATEOAS in Workflow Service** | **Rejected** | Violates hexagonal and BFF ingress boundaries; public REST and HATEOAS belong strictly in Platform BFFs (`seller-bff`). |
| **Direct Cross-Module Bean Injection (`com.grab.app`)** | **Rejected** | Bypasses service boundaries and prevents independent deployment; prohibited by `ServiceArchitectureTest`. |
| **Shared Global Command/Query Bus** | **Rejected** | Risks handler collisions and breaks schema-specific transaction manager binding. |

### Trade-offs

| Benefits | Trade-offs |
|:-----------|:-------------|
| **Independent Deployment & Pool Isolation:** `workflow-service` owns its own HikariCP pool (`workflowsDataSource`), Flyway schema (`workflows`), and worker threads. | **Network Hop for Synchronous Starts/Queries:** Internal callers invoke `/internal/v1/workflows/...` over HTTP contracts rather than in-process calls. |
| **Strict Bus Isolation:** Handlers register only with `workflowCommandBus` or `workflowQueryBus` via `WorkflowBusConfig`. | **Explicit Wiring:** Requires dedicated configuration beans, mappers, and transaction qualifiers. |

---

## 2. How It Works

### Core Concept

`workflow-service` (`com.grab.service.workflow`) exposes internal HTTP adapters (`WorkflowRuntimeCommandHttpAdapter`, `WorkflowRuntimeSignalHttpAdapter`, `WorkflowRuntimeQueryHttpAdapter`) under `/internal/v1/workflows`. Single-operation MapStruct mappers translate `workflow-http-contract` records into internal CQRS commands and queries routed through `workflowCommandBus` and `workflowQueryBus`. Command handlers execute under `@WorkflowTransactional` (`workflowsTransactionManager`) and `@WorkflowConcurrencyRetryable`, driving `DefaultWorkflowRuntime` (`workflow-core`), persisting state via `workflow-infrastructure`, writing `WorkflowTaskDispatchEvent` into `workflow_outbox_events`, and receiving participant outcomes via `WorkflowTaskOutcomeEventListener`.

```mermaid
flowchart TD
    HttpAdapter["WorkflowRuntime*HttpAdapter\n(/internal/v1/workflows/...)"] --> Bus["workflowCommandBus / workflowQueryBus"]
    Bus --> Handler["CQRS Handler\n(@WorkflowTransactional)"]
    Handler --> Runtime["DefaultWorkflowRuntime\n(workflow-core)"]
    Runtime --> Outbox["OutboxModule\n(workflow_outbox_events)"]
    Outbox -->|"Redpanda"| Outcome["WorkflowTaskOutcomeEvent"]
    Outcome --> Listener["WorkflowTaskOutcomeEventListener"]
    Listener --> Bus
```

### How It Works Step by Step

| Step | What Happens | Why |
|:-----|:-------------|:----|
| **1. Internal HTTP Ingress** | Caller sends `StartWorkflowHttpRequest` to `POST /internal/v1/workflows/start`. | Enforces API-only `workflow-http-contract` boundary with `InternalHttpExceptionHandler` RFC 7807 error mapping. |
| **2. Single-Operation Mapping** | `StartWorkflowHttpMapper` translates the HTTP request to `StartWorkflowRuntimeCommand`. | Decouples transport records from internal application command models. |
| **3. Scoped CQRS Dispatch** | Command is dispatched to `workflowCommandBus` and handled by `StartWorkflowRuntimeCommandHandler`. | Enforces single-responsibility command routing within `com.grab.service.workflow`. |
| **4. Transaction & Retry** | Handler executes under `@WorkflowTransactional(propagation = Propagation.REQUIRES_NEW)` and `@WorkflowConcurrencyRetryable`. | Guarantees atomic commit across execution state, node state, start receipt, and outbox rows. |
| **5. Runtime Coordination** | `StartWorkflowService` invokes `WorkflowExecutionStarter` (`DefaultWorkflowRuntime`), advancing the state machine. | Drives deterministic transitions and produces task dispatch and timer intents. |
| **6. Atomic Outbox & Redpanda** | `OutboxWorkflowDispatchPublisher` writes `WorkflowTaskDispatchEvent` to `workflow_outbox_events` for Redpanda topic `workflow.task.dispatched`. | Guarantees at-least-once task delivery without dual-write inconsistency. |
| **7. Outcome Event Ingress** | Participant completes work and emits `WorkflowTaskOutcomeEvent` (`workflow.task.outcome`). `WorkflowTaskOutcomeEventListener` dispatches `AcceptWorkflowSignalCommand`. | Completes asynchronous saga loop without direct coupling between services. |

---

## 3. How We Use It

### Component Responsibilities

| Component | Role | What It Does |
|:----------|:-----|:-------------|
| **`WorkflowRuntimeCommandHttpAdapter`** | Internal Write Endpoint | Exposes `POST /internal/v1/workflows/start` on `workflowCommandBus`. |
| **`WorkflowRuntimeSignalHttpAdapter`** | Internal Signal Endpoint | Exposes `POST /internal/v1/workflows/signals` on `workflowCommandBus`. |
| **`WorkflowRuntimeQueryHttpAdapter`** | Internal Read Endpoint | Exposes `GET /internal/v1/workflows/executions/{executionId}` and `/nodes` on `workflowQueryBus`. |
| **`WorkflowBusConfig`** | Scoped Bus Wiring | Registers `workflowCommandBus` and `workflowQueryBus` filtered to `com.grab.service.workflow`. |
| **`WorkflowRedpandaEventContractsConfig`** | Event Contract Wiring | Registers v1 Redpanda contracts for `workflow.task.dispatched` and `workflow.task.outcome`. |
| **`WorkflowTaskOutcomeEventListener`** | Inbound Event Listener | Consumes `WorkflowTaskOutcomeEvent` and dispatches `AcceptWorkflowSignalCommand`. |
| **`WorkflowTimerWorker`** | Background Poller | Polls due timers via `ClaimDueWorkflowTimerCommand` and `ProcessWorkflowTimerCommand` under `@CompetingWorkerJob`. |
| **`WorkflowModuleOutboxConfig`** | Outbox & Retention | Configures `workflowsOutboxModule`, `ShedLockSingletonJobExecutor`, and `WorkflowRetentionCleaner`. |
