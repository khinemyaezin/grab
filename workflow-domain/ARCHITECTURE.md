# `workflow-domain` Architecture

> Submodule docs: [workflow-core](workflow-core/ARCHITECTURE.md) · [workflow-participant](workflow-participant/ARCHITECTURE.md) · [workflow-testkit](workflow-testkit/ARCHITECTURE.md)

## 1. System Overview & Tech Stack

`workflow-domain` is a zero-dependency Java 21 workflow orchestration core SDK. It provides a strongly typed workflow authoring DSL (with sequential, parallel, conditional, wait, delay, fragment, and hook composition), a pure deterministic state-machine engine with reverse-dependency saga compensation, a hexagonal runtime layer over pluggable persistence/dispatch/timer SPIs, and participant-side step execution contracts. Infrastructure concerns (databases, brokers, codecs, schedulers, HTTP/DI frameworks) live outside this reactor behind narrow SPIs.

- **Language & Build**: Java 21 (`maven.compiler.release=21`, `-Xlint:all,-serial,-processing`), Apache Maven multi-module reactor (`io.workflow.domain:workflow-domain:1.0.0-SNAPSHOT`)
- **Runtime Dependencies**: Pure JDK 21 standard library (`java.*`) across all production modules — enforced by ArchUnit
- **Testing & Governance**: JUnit 5 (`5.10.5`), ArchUnit JUnit 5 (`1.3.0`), SLF4J API (`2.0.16`, test scope only)

```mermaid
flowchart TD
    APP["Host Orchestrator Service (Adapters / Controllers / Workers)"]
    WORKER["Participant Step Workers"]

    subgraph SDK["workflow-domain (Pure Java 21)"]
        subgraph CORE["workflow-core"]
            P_CORE["core (Identity, Status, Retry, Sealed Exceptions)"]
            P_DEF["definition (AST, Fluent DSL, Validator)"]
            P_ENG["engine (Pure Deterministic Transition Engine)"]
            P_RUN["runtime (Inbound Ports, Registry, Scope Auth, Outbound SPIs)"]
            P_RUN --> P_ENG --> P_DEF --> P_CORE
        end
        PART["workflow-participant (Step Handlers, Receipts, Wire Records)"]
        TEST["workflow-testkit (In-Memory SPI Fakes & ArchUnit Suite)"]
    end

    SPI["External Infrastructure (DB, Outbox/Broker, Timer Poller)"]

    APP --> P_RUN
    WORKER --> PART
    PART --> P_DEF
    PART --> P_CORE
    P_RUN -.-> SPI
    TEST --> CORE
    TEST --> PART
```

## 2. Directory Structure

```text
workflow-domain/
├── pom.xml                           # Parent reactor and shared dependency management
├── workflow-core/                    # Core types, DSL/AST, transition engine, runtime SPIs
│   └── src/main/java/io/workflow/domain/
│       ├── core/                     # Workflow identity, statuses, RetryPolicy, exceptions
│       ├── definition/               # AST nodes, fluent DSL, fragments/hooks, validator
│       ├── engine/                   # Pure deterministic transition engine and saga planner
│       └── runtime/                  # DefaultWorkflowRuntime, segregated ports, outbound SPIs
├── workflow-participant/             # Worker handler hierarchy, receipts, wire records
│   └── src/main/java/io/workflow/domain/participant/
└── workflow-testkit/                 # In-memory SPI fakes, test harness, ArchUnit rules
    └── src/main/java/io/workflow/domain/testkit/
```

## 3. Core Components & Key Classes

### Core, Definition & Engine (`workflow-core`)

| Component / Class | Responsibility | Dependencies |
| :--- | :--- | :--- |
| `Workflow` / `WorkflowDefinitionKey` | Uniquely identifies a workflow by `(name, definitionVersion, payloadVersion)` and lookup key `(name, definitionVersion)`. | `WorkflowPreconditions` |
| `WorkflowException` (sealed) | Root of the 7-subtype domain exception hierarchy (`Definition`, `Correlation`, `IdempotencyConflict`, `Concurrency`, `ReceiptConflict`, `Mapping`, `Authorization`). | JDK `RuntimeException` |
| `RetryPolicy` | Computes bounded exponential or fixed retry delays (`DEFAULT`, `exponential(...)`, `fixed(...)`, `noRetry()`). | `WorkflowPreconditions` |
| `WorkflowBuilder<I>` & `WorkflowDefinition<I, O>` | Fluent DSL compiling steps, groups, parallel waves, fragments, hooks, waits, delays, and result mappers into an immutable validated graph. | `GroupScope`, `WaveScope`, `WorkflowDefinitionValidator` |
| `WorkflowTransitionEngine` / `DefaultWorkflowTransitionEngine` | Pure transition function `(Definition, State, Event, Instant) -> WorkflowTransition` delegating to `Start`, `Signal`, and `Timer` transition handlers. | `StartTransitionHandler`, `SignalTransitionHandler`, `TimerTransitionHandler` |
| `WorkflowAdvancer` & `CompensationOrchestrator` | Reconciles node progression, dispatches forward leaves up to `parallelLimit`, and unwinds compensable tasks via `ReverseDependencyWavePlanner`. | `DefinitionIntegrityVerifier`, `NodeProgressionEvaluator`, `ForwardDispatchStrategy`, `ReverseDependencyWavePlanner` |

### Runtime, Participants & Verification (`workflow-core`, `workflow-participant`, `workflow-testkit`)

| Component / Class | Responsibility | Dependencies |
| :--- | :--- | :--- |
| `DefaultWorkflowRuntime` | Application orchestrator implementing `WorkflowExecutionStarter`, `WorkflowSignalIngress`, and `WorkflowTimerProcessor`. | `WorkflowDefinitionCatalog`, `WorkflowStartValidator`, `WorkflowTransitionEngine`, `WorkflowExecutionLoader`, `WorkflowTransitionRecorder`, receipt stores |
| `WorkflowExecutionLoader` & `WorkflowTransitionRecorder` | Authorizes `callerScope` via `ExactMatchScopeAuthorizer`, loads definitions/states, persists changed snapshots, and publishes dispatches/timers. | `WorkflowExecutionRepository`, `WorkflowExecutionMetadataReader`, `WorkflowDispatchPublisher`, `WorkflowTimerScheduler` |
| `WorkflowStepHandler<Q, R>` & `CompensableStepHandler<Q, R, C>` | LSP-compliant participant contracts separating forward-only steps from compensable steps. | `WorkflowStepDescriptor`, `StepCall` |
| `WorkflowTaskDispatchMessage` & `WorkflowTaskOutcomeMessage` | Transport-agnostic `Serializable` wire records exchanged between orchestrator and participants. | `WorkflowPhase`, `WorkflowSignalOutcome`, `WorkflowFailureClassification` |
| `WorkflowTestHarness` & `WorkflowArchitectureTest` | Zero-infrastructure in-memory harness wiring `DefaultWorkflowRuntime` plus ArchUnit rules enforcing zero third-party deps, acyclic package layers, and engine determinism. | In-memory fakes, ArchUnit JUnit 5 |

## 4. Key Data Flows

### 1. Authoring & Starting a Workflow Execution
1. Author declares typed steps via `WorkflowStepDescriptor` (`compensable`, `subsumed`, `irreversible`, or `assertion`) and composes a graph with `WorkflowBuilder.create(...).step(...).input(...).returns(...)`.
2. `WorkflowBuilder.returns(...)` checks for unfinished steps, appends `{name}.result` (`MapNode`), materializes `GroupScope` / `WaveScope` with causal compensation `dependsOn` links, and validates the tree via `WorkflowDefinitionValidator.validateAndIndex(...)`.
3. The host registers the definition in `InMemoryWorkflowDefinitionRegistry` and invokes `DefaultWorkflowRuntime.start(StartWorkflowCommand, now)`.
4. `DefaultWorkflowRuntime.start(...)` resolves the definition, runs `WorkflowStartValidator.validateStart(...)`, and checks `WorkflowStartReceiptStore.find(callerScope, idempotencyKey)` for idempotent replay or definition conflict.
5. On a new start, `StartTransitionHandler.start(...)` seeds all nodes as `PENDING`, delegates to `WorkflowAdvancer.advance(...)` to emit initial `WorkflowDispatch` and `WorkflowTimerIntent` lists, persists via `WorkflowTransitionRecorder.createAndRecord(...)`, and inserts the `WorkflowStartReceipt`.

### 2. Signal Ingestion, Retry & Saga Compensation
1. A participant executes work and returns a `WorkflowTaskOutcomeMessage`, which the host maps to a `WorkflowSignal` and passes to `DefaultWorkflowRuntime.accept(callerScope, signal, now)`.
2. `DefaultWorkflowRuntime.accept(...)` enforces `ExactMatchScopeAuthorizer.authorize(...)`, checks `payloadVersion`, and deduplicates on `signalReceiptStore.findByMessageId(...)`.
3. `SignalTransitionHandler.accept(...)` verifies definition/state compatibility, deduplicates `messageId` against `state.acceptedSignals()`, correlates via `SignalCorrelator.resolve(...)`, and updates node state:
   - `SUCCEEDED`: stores output and advances downstream nodes via `WorkflowAdvancer.advance(...)`.
   - `FAILED` (retryable with attempts remaining): `RetryScheduler.afterFailure(...)` sets `RETRY_WAIT` and emits a `RETRY` timer.
   - `FAILED` (fatal): `WorkflowAdvancer.handleRootFailure(...)` invokes `CompensationOrchestrator.startOrFinish(...)`.
4. `CompensationOrchestrator` escalates to `NEEDS_ATTENTION` if any `IRREVERSIBLE` or orphaned `SUBSUMED_BY_PARENT` task succeeded; otherwise plans reverse-dependency waves with `ReverseDependencyWavePlanner.plan(...)` and dispatches one wave at a time until reaching `COMPENSATED`.
5. `DefaultWorkflowRuntime` inserts the `WorkflowSignalReceipt` and persists changed state + side effects via `WorkflowTransitionRecorder.persistIfChanged(...)`.

### 3. Timer Firing (`RETRY`, `DELAY`, `DEADLINE`)
1. A background worker claims due leases via `WorkflowTimerLeaseStore.claimDue(...)` and invokes `DefaultWorkflowRuntime.onTimer(claim, now)`.
2. `TimerTransitionHandler.onTimer(...)` ignores terminal executions (`DUPLICATE`) and stale timers (`generation`, `logicalOperationId`, or `now < scheduledTime/dueAt` mismatch -> `IGNORED_STALE`).
3. Depending on `TimerPurpose`:
   - `RETRY`: moves `RETRY_WAIT -> PENDING` and advances (or escalates to `NEEDS_ATTENTION` if the node deadline already passed).
   - `DELAY`: synthesizes a `SUCCEEDED` signal with `WorkflowUnit.INSTANCE`.
   - `DEADLINE`: synthesizes an `UNKNOWN` signal and escalates to `NEEDS_ATTENTION`.

## 5. Architectural Patterns, Decisions & Gotchas

- **3-Module Acyclic Packaging + ArchUnit Governance**: Consolidating `core`, `definition`, `engine`, and `runtime` into `workflow-core` removes multi-POM overhead while `WorkflowArchitectureTest` continues to enforce strict package layering (`core` <- `definition` <- `engine` <- `runtime`), participant isolation from `engine`/`runtime`, zero third-party dependencies, and strict engine determinism.
- **Simple Key-Based Idempotency**: Start deduplication keys on `(callerScope, idempotencyKey)` and verifies matching `(definitionName, definitionVersion)`; signal deduplication keys on `messageId`. Two-tier payload/structural fingerprinting is intentionally omitted to minimize complexity.
- **Gotcha — Caller Owns the Transaction Boundary**: `DefaultWorkflowRuntime` carries no `@Transactional` annotations; wrap `start`, `accept`, and `onTimer` in a single atomic transaction spanning execution save, receipt insert, dispatch outbox publish, and timer schedule.
- **Gotcha — Compensation Signal Payload**: Compensation `SUCCEEDED` signals must carry `WorkflowUnit.INSTANCE`, otherwise `SignalTransitionHandler` throws `WorkflowCorrelationException`.
- **Gotcha — `onTimer` Skips Caller-Scope Auth**: `WorkflowTimerProcessor.onTimer(...)` trusts claims from `WorkflowTimerLeaseStore` and does not invoke `ExactMatchScopeAuthorizer`; never expose it to untrusted callers.
