# `workflow-testkit` Architecture

> Parent architecture: [../ARCHITECTURE.md](../ARCHITECTURE.md)

## 1. System Overview & Tech Stack

`workflow-testkit` supplies zero-infrastructure in-memory implementations of every `workflow-core` runtime SPI and `workflow-participant` receipt SPI, a pre-wired `WorkflowTestHarness`, end-to-end runtime contract tests, and the ArchUnit governance suite for the entire reactor. Consuming projects import it in `test` scope to verify workflows deterministically without databases or message brokers.

- **Language & Build**: Java 21 (`jar` packaging), `io.workflow.domain:workflow-testkit`
- **Compile Dependencies**: `workflow-core`, `workflow-participant`
- **Test Dependencies**: JUnit 5 (`5.10.5`), ArchUnit JUnit 5 (`1.3.0`)

```mermaid
flowchart LR
    TEST["Consumer / Contract Tests"] --> HARNESS["WorkflowTestHarness"]
    HARNESS --> RT["DefaultWorkflowRuntime (workflow-core)"]
    HARNESS --> REG["InMemoryWorkflowDefinitionRegistry"]
    HARNESS --> EXEC["InMemoryWorkflowExecutionStore"]
    HARNESS --> RCPT["InMemoryWorkflowReceiptStores"]
    HARNESS --> INFRA["InMemoryWorkflowInfrastructure"]

    ARCH["WorkflowArchitectureTest (ArchUnit)"] -. "scans bytecode" .-> PROD["core, definition, engine, runtime, participant"]
```

## 2. Directory Structure

```text
workflow-testkit/
├── pom.xml                           # Depends on core, participant, and ArchUnit (test)
└── src/
    ├── main/java/io/workflow/domain/testkit/
    │   ├── WorkflowTestHarness.java          # Pre-wired runtime and in-memory SPIs
    │   ├── InMemoryWorkflowExecutionStore.java # Execution and metadata store fake
    │   ├── InMemoryWorkflowReceiptStores.java  # Start and signal receipt store fake
    │   └── InMemoryWorkflowInfrastructure.java # Dispatch, timer, and step-receipt fake
    └── test/java/io/workflow/domain/testkit/
        ├── WorkflowArchitectureTest.java       # ArchUnit rules for all production packages
        └── WorkflowRuntimeContractTest.java    # End-to-end runtime contract tests
```

## 3. Core Components & Key Classes

### In-Memory SPI Fakes & Harness (`src/main/java/.../testkit/`)

| Component / Class | Responsibility | Dependencies |
| :--- | :--- | :--- |
| `WorkflowTestHarness` | Assembles `DefaultWorkflowRuntime` wired to in-memory registry, execution store, receipt stores, infrastructure, and `ExactMatchScopeAuthorizer`. | `DefaultWorkflowRuntime`, `WorkflowTransitionEngineFactory`, all in-memory fakes |
| `InMemoryWorkflowExecutionStore` | Implements `WorkflowExecutionRepository` and `WorkflowExecutionMetadataReader` with optimistic version checks (`WorkflowConcurrencyException`). | `WorkflowStoredExecution`, `WorkflowExecutionMetadata` |
| `InMemoryWorkflowReceiptStores` | Implements `WorkflowStartReceiptStore` and `WorkflowSignalReceiptStore`, throwing `WorkflowReceiptConflictException` on duplicate keys. | `WorkflowStartReceipt`, `WorkflowSignalReceipt` |
| `InMemoryWorkflowInfrastructure` | Implements `WorkflowDispatchPublisher`, `WorkflowTimerScheduler`, `WorkflowStepReceiptRepository`, and `WorkflowStepReceiptCleaner`, exposing `publishedDispatches()` and `scheduledTimers()`. | `WorkflowDispatch`, `WorkflowTimerIntent`, `WorkflowStepReceipt` |

### Governance & Contract Suites (`src/test/java/.../testkit/`)

| Component / Class | Responsibility | Dependencies |
| :--- | :--- | :--- |
| `WorkflowArchitectureTest` | Verifies zero third-party deps, acyclic package boundaries (`core` <- `definition` <- `engine` <- `runtime`, `participant` isolated), and strict engine determinism. | ArchUnit `ClassFileImporter`, `ArchRuleDefinition` |
| `WorkflowRuntimeContractTest` | Verifies idempotent start, scope authorization, signal dedupe, LSP participant handlers, step receipt cleanup, and deadline timer escalation. | `WorkflowTestHarness`, JUnit 5 |

## 4. Key Data Flows

### 1. In-Memory End-to-End Workflow Testing
1. A test instantiates `new WorkflowTestHarness()` and registers a `WorkflowDefinition` via `harness.registry().register(definition)`.
2. The test starts an execution via `harness.runtime().start(command, t0)` with a fixed `Instant`.
3. Outgoing dispatches and timers are read from `harness.infrastructure().publishedDispatches()` and `scheduledTimers()`.
4. The test feeds `WorkflowSignal`s into `harness.runtime().accept(...)` or `WorkflowTimerClaim`s into `onTimer(...)`, then inspects persisted state via `harness.executionStore().find(...)`.

### 2. Automated Architecture Verification (`mvn verify`)
1. `WorkflowArchitectureTest` imports non-test bytecode across `io.workflow.domain.{core,definition,engine,runtime,participant}`.
2. Fails the build on any dependency outside `java..` and `io.workflow.domain..`, any reversed package dependency, or any non-deterministic clock/random call inside `io.workflow.domain.engine..`.

## 5. Architectural Patterns, Decisions & Gotchas

- **Test-Scope Only Artifact**: Packaged as a normal JAR for downstream `<scope>test</scope>` imports; never include on production runtimes.
- **Faithful Optimistic Concurrency Simulation**: `InMemoryWorkflowExecutionStore` starts created versions at `1L` and throws `WorkflowConcurrencyException` on stale-version saves.
- **Gotcha — Not Thread-Safe**: Backed by plain `LinkedHashMap` and `ArrayList`; create a fresh `WorkflowTestHarness` per test.
- **Gotcha — No Real Serialization Round-Trip**: `InMemoryWorkflowExecutionStore.find(...)` stores Java objects directly in memory; pair testkit unit tests with persistence adapter integration tests to verify real JSON/DB codecs and transaction rollback behavior.
