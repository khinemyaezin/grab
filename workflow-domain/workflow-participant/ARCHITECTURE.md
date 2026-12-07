# `workflow-participant` Architecture

> Parent architecture: [../ARCHITECTURE.md](../ARCHITECTURE.md)

## 1. System Overview & Tech Stack

`workflow-participant` defines the lightweight contract SDK imported by step worker services (participants) that execute workflow tasks and compensations. While it compiles against `workflow-core` to reuse `WorkflowStepDescriptor` and core status enums, ArchUnit strictly forbids any reference to `io.workflow.domain.engine..` or `io.workflow.domain.runtime..`, keeping worker code decoupled from orchestration internals.

- **Language & Build**: Java 21 (`jar` packaging), `io.workflow.domain:workflow-participant`
- **Dependencies**: `workflow-core` (compile); JUnit 5 (`test`)
- **Runtime Third-Party Dependencies**: None (pure JDK 21; wire contracts implement `java.io.Serializable`)

```mermaid
flowchart LR
    ORCH["Orchestrator Transport (Outbox / Broker)"] -- "WorkflowTaskDispatchMessage" --> ADAPTER["Participant Worker Adapter"]
    ADAPTER --> RCPT["WorkflowStepReceiptRepository (Idempotency Check)"]
    ADAPTER --> HANDLER["WorkflowStepHandler / CompensableStepHandler"]
    HANDLER --> DESC["WorkflowStepDescriptor (workflow-core)"]
    ADAPTER -- "WorkflowTaskOutcomeMessage" --> ORCH
    CLEAN["Scheduled Retention Job"] --> CLEANER["WorkflowStepReceiptCleaner"]
```

## 2. Directory Structure

```text
workflow-participant/
├── pom.xml                           # Depends only on workflow-core
└── src/main/java/io/workflow/domain/participant/
    ├── handler/                      # Step handler hierarchy and StepCall metadata
    ├── receipt/                      # Participant idempotency receipt model and SPIs
    └── contract/                     # Transport-agnostic dispatch and outcome records
```

## 3. Core Components & Key Classes

### Step Handlers (`handler/`)

| Component / Class | Responsibility | Dependencies |
| :--- | :--- | :--- |
| `WorkflowStepHandler<Q, R>` | Base interface for forward-only step workers (`descriptor()`, `invoke(Q request, StepCall call)`). | `WorkflowStepDescriptor`, `StepCall` |
| `CompensableStepHandler<Q, R, C>` | Sub-interface extending `WorkflowStepHandler<Q, R>` with typed `compensate(C undoPayload, StepCall call)` and narrowed `WorkflowStepDescriptor<Q, R, C>`. | `WorkflowStepHandler`, `WorkflowStepDescriptor`, `StepCall` |
| `StepCall` | Immutable execution metadata passed to handlers (`callerScope`, `executionId`, `nodeId`, `logicalOperationId`, `attemptId`, `attempt`, `phase`, `definitionName`, `definitionVersion`, `payloadVersion`). | `WorkflowPhase`, `WorkflowPreconditions` |

### Idempotency Receipts (`receipt/`)

| Component / Class | Responsibility | Dependencies |
| :--- | :--- | :--- |
| `WorkflowStepReceipt` | Durable participant-side receipt keyed by `logicalOperationId` storing `operation`, `phase`, `outcome`, serialized `payloadJson`, `failureClassification`, `errorCode`, `errorMessage`, and `recordedAt`. | `WorkflowPhase`, `WorkflowSignalOutcome`, `WorkflowFailureClassification` |
| `WorkflowStepReceiptRepository` | Hot-path SPI (`findByLogicalOperationId`, `saveIfAbsent`) guaranteeing exactly-once logical side effects under at-least-once delivery. | `WorkflowStepReceipt` |
| `WorkflowStepReceiptCleaner` | Segregated `@FunctionalInterface` (`deleteRecordedBefore(Instant cutoff, int batchSize)`) for periodic receipt retention cleanup. | `java.time.Instant` |

### Transport Wire Contracts (`contract/`)

| Component / Class | Responsibility | Dependencies |
| :--- | :--- | :--- |
| `WorkflowTaskDispatchMessage` | `Serializable` command envelope sent from orchestrator to participant containing routing metadata, `logicalOperationId`, `attemptId`, `phase`, and required non-blank `payloadJson`. | `WorkflowPhase`, `WorkflowPreconditions` |
| `WorkflowTaskOutcomeMessage` | `Serializable` reply envelope sent back to orchestrator containing `messageId`, correlation IDs, `outcome`, optional `payloadJson`, `failureClassification`, error details, and `occurredAt`. | `WorkflowPhase`, `WorkflowSignalOutcome`, `WorkflowFailureClassification` |

## 4. Key Data Flows

### 1. Idempotent Forward or Compensation Step Execution
1. Participant adapter receives a `WorkflowTaskDispatchMessage` and constructs a `StepCall`.
2. Adapter checks `WorkflowStepReceiptRepository.findByLogicalOperationId(msg.logicalOperationId())`. On a hit, it replays the cached outcome directly as a `WorkflowTaskOutcomeMessage` without re-executing business logic.
3. On a miss, adapter deserializes `payloadJson` using the handler's `WorkflowStepDescriptor` and calls `WorkflowStepHandler.invoke(request, call)` (for `FORWARD`) or `CompensableStepHandler.compensate(undoPayload, call)` (for `COMPENSATION`).
4. Adapter saves `WorkflowStepReceipt` via `saveIfAbsent(...)` atomically with its local write and emits a `WorkflowTaskOutcomeMessage`.

### 2. Receipt Retention Cleanup
1. A scheduled background job invokes `WorkflowStepReceiptCleaner.deleteRecordedBefore(cutoff, batchSize)` in bounded batches.
2. Hot-path worker adapters inject only `WorkflowStepReceiptRepository`.

## 5. Architectural Patterns, Decisions & Gotchas

- **Liskov Substitution via Segregated Handler Hierarchy**: Read-only, irreversible, and subsumed steps implement `WorkflowStepHandler<Q, R>` only — never an unsupported `compensate(...)` stub.
- **ArchUnit Isolation**: `WorkflowArchitectureTest` forbids `io.workflow.domain.participant..` from importing `io.workflow.domain.engine..` or `io.workflow.domain.runtime..`.
- **Gotcha — `WorkflowTaskOutcomeMessage` Failure Classification Invariant**: Passing any `failureClassification` other than `UNCLASSIFIED` when `outcome != FAILED` throws `IllegalArgumentException`.
- **Gotcha — `WorkflowTaskDispatchMessage.payloadJson` Must Be Non-Blank**: Even empty/unit payloads must serialize as a non-blank string (e.g., `"{}"`), while `WorkflowTaskOutcomeMessage.payloadJson`, `errorCode`, and `errorMessage` may be `null`.
- **Gotcha — Key Receipts by `logicalOperationId`, Not `attemptId`**: Retries increment `attempt` and `attemptId` while preserving `logicalOperationId`; keying by `logicalOperationId` prevents duplicate mutations on retry.
