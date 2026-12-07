# Tech Spec: Workflow Runtime Coordinator, Registry & SPI Ports

- **Summary:** Runtime orchestration coordinator (`DefaultWorkflowRuntime`), definition catalog, scope authorizer, inbound ports, and persistence/dispatch/timer SPIs in `io.workflow.domain.runtime`.
- **Type:** Architecture Pattern
- **Feature Spec:** [Standalone Headless Workflow Service & Contracts](../../features/feat_014-headless-workflow-runtime-and-port-protocol.md)

---

## 1. Problem & Decision

### What breaks without this?

The pure `WorkflowTransitionEngine` cannot load definitions, enforce caller scope authorization, deduplicate start/signal receipts, or persist transitions on its own. Without an explicit SPI boundary between runtime coordination and Spring/JPA/Outbox adapters, persistence and messaging concerns leak into the core SDK and prevent in-memory contract testing.

### Decision

| Option | Decision | Why |
|:-------|:---------|:----|
| **Pure Java Runtime + SPI Ports (`io.workflow.domain.runtime`)** | **Adopted** | Coordinates engine transitions with idempotency receipts, scope authorization, and SPI ports that bind either to `workflow-infrastructure` (PostgreSQL/Outbox) or `workflow-testkit` (in-memory). |
| **Direct Spring/JPA Calls Inside Runtime** | **Rejected** | Couples `workflow-core` to Spring Data and PostgreSQL, breaking `WorkflowArchitectureTest` and fast in-memory contract tests. |

### Trade-offs

| Benefits | Trade-offs |
|:-----------|:-------------|
| **Swappable Infrastructure:** The exact same `DefaultWorkflowRuntime` runs against `InMemoryWorkflowInfrastructure` in tests and `JpaWorkflowExecutionStore` in `workflow-service`. | **SPI Wiring Boilerplate:** `WorkflowConfiguration` in `workflow-service` must wire all catalog, validator, repository, receipt, dispatch, and timer beans. |
| **Centralized Idempotency & Security:** Start/signal receipt checks and `ExactMatchScopeAuthorizer` execute consistently before engine transitions. | **Optimistic Concurrency Retries:** Callers/handlers (`@WorkflowConcurrencyRetryable`) must retry transient `WorkflowConcurrencyException` conflicts. |

---

## 2. How It Works

### Core Concept

`DefaultWorkflowRuntime` implements three inbound runtime ports (`WorkflowExecutionStarter`, `WorkflowSignalIngress`, `WorkflowTimerProcessor`). On each call, it resolves the `WorkflowDefinition` from `WorkflowDefinitionCatalog`, validates caller scope via `ExactMatchScopeAuthorizer` and `WorkflowStartValidator`, checks `WorkflowStartReceiptStore` or `WorkflowSignalReceiptStore` for idempotency, invokes `WorkflowTransitionEngine`, and delegates persistence, dispatch publishing, and timer scheduling to `WorkflowTransitionRecorder`.

```mermaid
flowchart TD
    Inbound["Inbound Ports\n(Starter / SignalIngress / TimerProcessor)"] --> Runtime["DefaultWorkflowRuntime"]
    Runtime --> Catalog["WorkflowDefinitionCatalog & StartValidator"]
    Runtime --> Receipts["Start & Signal Receipt Stores"]
    Runtime --> Loader["WorkflowExecutionLoader & ScopeAuthorizer"]
    Runtime --> Engine["WorkflowTransitionEngine"]
    Runtime --> Recorder["WorkflowTransitionRecorder"]
    Recorder --> SPI["Outbound SPIs\n(Repository, DispatchPublisher, TimerScheduler)"]
```

### Subpackage Responsibilities

| Subpackage | Key Types | Role |
|:-----------|:----------|:-----|
| **`port`** | `WorkflowExecutionStarter`, `WorkflowSignalIngress`, `WorkflowTimerProcessor`, `StartWorkflowCommand`, `RuntimeStartResult`, `RuntimeSignalResult`, `RuntimeOperationResult` | Inbound pure-Java runtime use-case ports and immutable command/result records. |
| **`registry`** | `WorkflowDefinitionCatalog`, `WorkflowDefinitionRegistrar`, `WorkflowDefinitionProvider`, `InMemoryWorkflowDefinitionRegistry`, `WorkflowStartValidator` | Discovers, validates, and resolves versioned `WorkflowDefinition` instances. |
| **`security`** | `ExactMatchScopeAuthorizer` | Enforces `callerScope` isolation between workflow callers and executions. |
| **`service`** | `DefaultWorkflowRuntime`, `WorkflowExecutionLoader`, `WorkflowTransitionRecorder` | Orchestrates receipt checks, optimistic locking loads, engine evaluation, and atomic SPI recording. |
| **`spi/persistence`** | `WorkflowExecutionRepository`, `WorkflowExecutionMetadataReader`, `WorkflowExecutionMetadata`, `WorkflowStoredExecution` | Persistence SPI for creating, loading, and saving versioned execution snapshots. |
| **`spi/receipt`** | `WorkflowStartReceiptStore`, `WorkflowStartReceipt`, `WorkflowSignalReceiptStore`, `WorkflowSignalReceipt`, `WorkflowSignalReceiptStatus` | Idempotency receipt SPIs for start commands and transport signal messages. |
| **`spi/dispatch`** | `WorkflowDispatchPublisher` | Outbound SPI for publishing `WorkflowDispatch` intents (implemented by `OutboxWorkflowDispatchPublisher`). |
| **`spi/timer`** | `WorkflowTimerScheduler`, `WorkflowTimerLeaseStore`, `WorkflowTimerClaim` | Timer scheduling and pessimistic lease-claiming SPIs (implemented by `JpaWorkflowTimerScheduler`). |

---

## 3. How We Use It

### Architectural Rules

1. Classes in `io.workflow.domain.runtime..` **MUST NOT** depend on `participant..` or any third-party library (`WorkflowArchitectureTest`).
2. `workflow-service` handlers **MUST** invoke `DefaultWorkflowRuntime` only through its inbound ports (`WorkflowExecutionStarter`, `WorkflowSignalIngress`, `WorkflowTimerProcessor`) inside `@WorkflowTransactional` boundaries.
3. Infrastructure adapters in `workflow-infrastructure` **MUST** implement `spi/persistence`, `spi/receipt`, `spi/dispatch`, and `spi/timer` without leaking JPA entities or Spring types into `io.workflow.domain.runtime`.
4. `ExactMatchScopeAuthorizer` **MUST** guard execution loads and signal/query access against cross-scope access.

### Source Location
- Package root: [io.workflow.domain.runtime](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/workflow-domain/workflow-core/src/main/java/io/workflow/domain/runtime)
