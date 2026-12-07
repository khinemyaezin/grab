# Workflow Orchestration & Durable Saga Runtime System Design

## 1. Business Requirement

### What does the business need?

Modern e-commerce operations—such as multi-channel product publishing, variant updates, inventory/pricing coordination, and checkout fulfillment—span multiple autonomous bounded contexts (`catalog`, `inventory`, `pricing`, `saleschannel`, `cart`, and `order`).

Under the platform's standalone service architecture, each service group owns an isolated PostgreSQL database and dedicated schema per bounded context. Because distributed two-phase commit (2PC/XA) transactions are prohibited to protect availability and avoid distributed locks, the platform requires a **durable, event-driven workflow orchestration runtime**. This runtime must coordinate multi-step sagas across isolated service transactions, guarantee at-least-once task dispatch, support parallel branches and delays, execute reverse-dependency compensation on failure, and maintain full execution auditability.

### What happens if we don't solve this?

- **Data Inconsistency Across Domains**: Partial failures (e.g., product created in catalog while channel publishing or inventory setup fails) leave orphaned records across isolated databases.
- **Cascading Connection Pool Starvation**: Chaining synchronous cross-service HTTP calls inside open database transactions ties up HikariCP connections and risks platform-wide outages.
- **Untracked Business Operations**: Without durable execution snapshots, per-node state tracking, and receipt logs, process restarts or dropped messages lose in-flight operations.
- **Uncontrolled Rollbacks**: Without reverse topological compensation, rolling back failed multi-step operations requires error-prone manual intervention.
- **Silent Duplicate Executions**: Without start idempotency keys and signal receipt deduplication, retries cause duplicate workflow starts or corrupted state transitions.

---

## 2. Current State & Problem

### How did the legacy system work?

> Before this design, multi-step operations were handled by sequential runners embedded inside monolithic web controllers and domain packages, executing without version pinning, parallel branches, or dependency-aware rollback.

```mermaid
flowchart LR
    Client["Client / Platform Ingress"] --> LegacyCtrl["Legacy Web Controller\n(store/workflows)"]
    LegacyCtrl --> StepRunner["Linear Step Runner\n(Sequential Only)"]
    StepRunner --> SyncCall["Direct Cross-Domain\nRepository Mutation"]
    SyncCall -.-x Fail["❌ Monolithic Coupling, No Parallel Steps, Unsafe Batch Rollback, Native SQL"]
```

### What problems did it have?

| # | Problem | Impact |
|:--|:--------|:-------|
| 1 | **Monolithic Ingress Entanglement** | REST controllers were embedded directly inside workflow packages, exposing internal state and blocking standalone service extraction. |
| 2 | **Sequential-Only Execution** | The legacy engine only supported linear step chains, preventing parallel branches, conditional routing, and durable delays. |
| 3 | **Unpinned & Untyped Definitions** | Workflow state relied on untyped maps without definition version pinning, causing in-flight executions to break across deployments. |
| 4 | **Unsafe Batch Compensation** | Failed steps dispatched rollback actions as an uncontrolled batch instead of strict reverse topological dependency order. |
| 5 | **Native SQL & Repository Violations** | Timer and signal claiming relied on native SQL (`nativeQuery = true`), violating persistence invariants and risking lock contention. |
| 6 | **Missing Idempotency Receipts** | Lack of durable start and signal receipts allowed duplicate starts or replayed task outcomes to corrupt execution state. |

---

## 3. Solution Overview

### Architecture

> The current architecture separates a zero-dependency pure Java workflow SDK (`workflow-domain`), a reusable JPA/Outbox adapter layer (`workflow-infrastructure`), and a standalone headless microservice (`workflow-service`) communicating over internal HTTP contracts and Redpanda-backed transactional outbox events.

```mermaid
flowchart TD
    subgraph Ingress ["🌐 Platform Edge & Callers"]
        Caller["Platform BFF / Internal Service"]
    end

    subgraph WorkflowSvc ["⚙️ Standalone Workflow Service (workflow-service)"]
        HttpAdapter["Internal HTTP Adapters\n(/internal/v1/workflows/...)"]
        CQRS["Scoped CQRS Buses\n(workflowCommandBus / workflowQueryBus)"]
        Runtime["DefaultWorkflowRuntime\n(workflow-core Engine)"]
        TimerWorker["WorkflowTimerWorker\n(Pessimistic Lease Poller)"]
        DB[("PostgreSQL\n(workflows schema)")]
    end

    subgraph Messaging ["📦 Transactional Outbox & Redpanda"]
        Outbox["OutboxModule\n(workflow_outbox_events)"]
        BusEvents["Redpanda Topics\n(workflow.task.dispatched / outcome)"]
    end

    subgraph Participants ["🔒 Domain Participants"]
        Executor["WorkflowStepDispatchExecutor\n(workflow-participant)"]
    end

    Caller -->|"workflow-http-contract"| HttpAdapter
    HttpAdapter --> CQRS
    CQRS --> Runtime
    TimerWorker --> CQRS
    Runtime <-->|"JPA Derived Queries"| DB
    Runtime -->|"Atomic Event Intent"| Outbox
    Outbox -->|"Outbox Relay"| BusEvents
    BusEvents -->|"Task Dispatch"| Executor
    Executor -->|"WorkflowTaskOutcomeEvent"| BusEvents
    BusEvents -->|"@EventListener"| CQRS
```

### Key Components

| Component | Module | What It Does |
|:----------|:-------|:-------------|
| **Pure Workflow SDK** | `workflow-domain/workflow-core` | Zero-dependency Java 21 DSL (`WorkflowBuilder`), node graph (`SequenceNode`, `ParallelNode`, `ConditionalNode`, `DelayNode`, `MapNode`, `TaskNode`, `WaitForSignalNode`), `WorkflowTransitionEngine`, `CompensationPlanner`, and `DefaultWorkflowRuntime`. |
| **Participant SDK** | `workflow-domain/workflow-participant` | Defines participant step handler contracts (`WorkflowStepHandler`, `CompensableStepHandler`), dispatch/outcome messages (`WorkflowTaskDispatchMessage`, `WorkflowTaskOutcomeMessage`), and step receipt contracts (`WorkflowStepReceiptRepository`). |
| **Workflow Testkit** | `workflow-domain/workflow-testkit` | Provides `WorkflowTestHarness`, `InMemoryWorkflowInfrastructure`, and in-memory receipt/execution stores for fast deterministic unit and contract testing. |
| **Persistence & Outbox Adapters** | `workflow-infrastructure` | Implements runtime SPIs using Spring Data derived JPA repositories (`JpaWorkflowExecutionStore`, `JpaWorkflowStartReceiptStore`, `JpaWorkflowSignalReceiptStore`, `JpaWorkflowTimerScheduler`), `OutboxWorkflowDispatchPublisher`, `WorkflowStepDispatchExecutor`, and `WorkflowRetentionCleaner`. |
| **Internal HTTP Contracts** | `service/workflow/workflow-http-contract` | API-only immutable Java records (`StartWorkflowHttpRequest`, `WorkflowStartHttpResponse`, `AcceptWorkflowSignalHttpRequest`, `WorkflowSignalHttpResponse`, `WorkflowRuntimeHttpResponse`, `WorkflowNodeHttpResponse`). |
| **Event Contracts** | `service/workflow/workflow-event-contract` & `WorkflowRedpandaEventContractsConfig` | Registers Redpanda integration contracts for `workflow.task.dispatched` (`WorkflowTaskDispatchEvent`) and `workflow.task.outcome` (`WorkflowTaskOutcomeEvent`) v1 events partitioned by `executionId`. |
| **Headless Workflow Service** | `service/workflow/workflow-service` | Standalone Spring Boot service exposing `/internal/v1/workflows/...` HTTP adapters, scoped `workflowCommandBus` / `workflowQueryBus`, `@WorkflowTransactional` handlers, `WorkflowTaskOutcomeEventListener`, `WorkflowTimerWorker`, and ShedLock-coordinated `OutboxModule` jobs. |

### How It Works (End-to-End Flow)

> A caller starts a workflow via `workflow-service`'s internal HTTP contract. `DefaultWorkflowRuntime` evaluates the transition, persists execution state and start receipts atomically with `workflow_outbox_events` in PostgreSQL, and dispatches tasks asynchronously via Redpanda until completion or reverse compensation.

```mermaid
sequenceDiagram
    autonumber
    participant Caller as Caller (BFF / Service)
    participant HTTP as WorkflowRuntimeCommandHttpAdapter
    participant Handler as StartWorkflowRuntimeCommandHandler
    participant Runtime as DefaultWorkflowRuntime
    participant DB as PostgreSQL (workflows schema)
    participant Outbox as OutboxModule / Redpanda
    participant Part as Domain Participant

    Caller->>HTTP: POST /internal/v1/workflows/start (StartWorkflowHttpRequest)
    HTTP->>Handler: Dispatch StartWorkflowRuntimeCommand
    Handler->>Runtime: start(StartWorkflowCommand, now)
    Runtime->>DB: Save workflow_execution, node_execution, start_receipt
    Runtime->>DB: Enqueue WorkflowTaskDispatchEvent in workflow_outbox_events
    DB-->>HTTP: TX Committed
    HTTP-->>Caller: WorkflowStartHttpResponse (executionId, status)

    Outbox->>Part: Publish workflow.task.dispatched
    Part->>Part: Execute local step & record step receipt
    Part-->>Outbox: Emit workflow.task.outcome (WorkflowTaskOutcomeEvent)

    Outbox->>Handler: WorkflowTaskOutcomeEventListener -> AcceptWorkflowSignalCommand
    Handler->>Runtime: acceptSignal(...) & record workflow_signal_receipt
    DB-->>Handler: TX Committed (COMPLETED / next step / COMPENSATING)
```

---

## 4. Technology & Design Decisions

| Decision | Choice | Why (not alternatives) |
|:---------|:-------|:-----------------------|
| **Architecture Style** | Standalone Orchestrated Saga (`workflow-service`) | Centralizes flow visibility, version-pinned execution, and reverse topological compensation; avoids distributed choreography spaghetti. |
| **Third-Party Engines** | Custom Pure Java SDK (`workflow-domain`) | Zero-dependency Java 21 engine avoids external Temporal/Camunda cluster overhead and aligns with existing PostgreSQL + Outbox + Redpanda infrastructure. |
| **Service Boundary** | Internal HTTP Contracts + Event Choreography | Replaces legacy in-process calls with `workflow-http-contract` (`/internal/v1/workflows/...`) and asynchronous Redpanda events (`workflow.task.dispatched` / `workflow.task.outcome`). |
| **CQRS & Transaction Isolation** | Scoped `workflowCommandBus` / `workflowQueryBus` + `workflowsTransactionManager` | Enforces strict read/write separation, isolates `workflows` HikariCP pool and Flyway schema (`V1__workflow_schema.sql`), and retries transient concurrency conflicts via `@WorkflowConcurrencyRetryable`. |
| **Idempotency & Receipts** | Composite Start Receipts + Signal Transport Receipts + Step Receipts | `workflow_start_receipt` (`caller_scope`, `idempotency_key`), `workflow_signal_receipt` (`transport_message_id`), and `WorkflowStepReceipt` prevent duplicate starts, signal replays, and duplicate participant execution. |
| **Concurrency & Timer Leases** | Optimistic Locking (`version`) + `@Lock(LockModeType.PESSIMISTIC_WRITE)` | Optimistic version checks guard `workflow_execution` mutations; `JpaWorkflowTimerScheduler` claims due/expired timers using JPA pessimistic write locks (`WorkflowTimerWorker` + `ShedLockSingletonJobExecutor` for outbox/retention jobs). |
| **Query Compliance** | Spring Data Derived Queries & JPQL | Avoids `nativeQuery = true` across all `workflow-infrastructure` JPA repositories, preserving architectural compliance and Testcontainers PostgreSQL portability. |

---

## 5. Feature & Module Breakdown

> The orchestration platform is structured into three core architectural pillars corresponding to the foundational feature specifications.

```mermaid
flowchart TD
    SD["📐 Workflow Orchestration System Design"]
    F1["🧩 Pillar 1: Pure Java Workflow DSL & Deterministic Engine"]
    F2["🧩 Pillar 2: Multi-Schema Persistence, Receipts & Timer Leases"]
    F3["🧩 Pillar 3: Standalone Headless Service & Event Contracts"]

    SD --> F1
    SD --> F2
    SD --> F3
```

| # | Feature / Pillar | What It Solves | Current Module Scope | Feature Spec |
|:--|:-----------------|:---------------|:---------------------|:-------------|
| 1 | **Pure Java Workflow DSL & Deterministic Engine** | Provides a zero-dependency typed DSL supporting sequences, choices, parallel branches, maps, delays, signals, and reverse topological compensation. | `workflow-domain` (`workflow-core`, `workflow-participant`, `workflow-testkit`) | [feat_012-durable-workflow-orchestration-and-saga-runtime.md](../features/feat_012-durable-workflow-orchestration-and-saga-runtime.md) |
| 2 | **Multi-Schema Persistence, Receipts & Timer Leases** | Guarantees durable execution snapshots, start/signal/step receipt idempotency, retention cleanup, and pessimistic lease-based timer scheduling without native SQL. | `workflow-infrastructure` (`JpaWorkflowExecutionStore`, `JpaWorkflowTimerScheduler`, `OutboxWorkflowDispatchPublisher`, `WorkflowStepDispatchExecutor`) | [feat_013-workflow-persistence-receipts-and-timer-leases.md](../features/feat_013-workflow-persistence-receipts-and-timer-leases.md) |
| 3 | **Standalone Headless Service & Contracts** | Decouples orchestration into an independently deployable service with `/internal/v1/workflows/...` HTTP contracts, scoped CQRS buses, and Redpanda outbox eventing. | `service/workflow` (`workflow-service`, `workflow-http-contract`, `workflow-event-contract`) | [feat_014-headless-workflow-runtime-and-port-protocol.md](../features/feat_014-headless-workflow-runtime-and-port-protocol.md) |
