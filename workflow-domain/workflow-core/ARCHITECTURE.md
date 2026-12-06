# `workflow-core` Architecture

> Parent architecture: [../ARCHITECTURE.md](../ARCHITECTURE.md)

## 1. System Overview & Tech Stack

`workflow-core` is the consolidated, zero-dependency Java 21 orchestrator SDK containing four strictly layered internal packages: `core` (identity, status, retry, sealed exceptions), `definition` (AST, fluent DSL, fragments/hooks, validator), `engine` (pure deterministic transition state machine and saga planner), and `runtime` (segregated inbound ports, scope authorization, definition registry, and outbound SPIs).

- **Language & Build**: Java 21 (`jar` packaging), `io.workflow.domain:workflow-core`
- **Runtime Dependencies**: Pure JDK 21 standard library (`java.*`) only
- **Testing**: JUnit 5 (`WorkflowCoreTest`, `WorkflowDefinitionModuleTest`, `WorkflowTransitionEngineTest`)

```mermaid
flowchart TD
    subgraph CORE_MOD["workflow-core (Pure Java 21)"]
        RUN["runtime (DefaultWorkflowRuntime, Inbound Ports, Outbound SPIs)"]
        ENG["engine (DefaultWorkflowTransitionEngine, Advancer, Compensation)"]
        DEF["definition (WorkflowBuilder, AST Nodes, Validator)"]
        PRIM["core (Workflow, Statuses, RetryPolicy, Sealed Exceptions)"]
    end

    RUN --> ENG
    RUN --> DEF
    RUN --> PRIM
    ENG --> DEF
    ENG --> PRIM
    DEF --> PRIM
```

## 2. Directory Structure

```text
workflow-core/
├── pom.xml                           # Zero-dependency JAR build configuration
└── src/
    ├── main/java/io/workflow/domain/
    │   ├── core/
    │   │   ├── identity/             # Workflow, WorkflowDefinitionKey, WorkflowUnit
    │   │   ├── status/               # Execution, node, phase, signal, timer enums
    │   │   ├── retry/                # RetryPolicy with exponential/fixed backoff
    │   │   ├── exception/            # Sealed WorkflowException hierarchy (8 classes)
    │   │   └── validation/           # Shared WorkflowPreconditions guards
    │   ├── definition/
    │   │   ├── model/                # WorkflowDefinition, descriptors, CompensationSpec, StepContext
    │   │   ├── node/                 # Sealed 6-node WorkflowNode AST and ConditionalNode
    │   │   ├── dsl/                  # WorkflowBuilder, scopes, StepSpec, fragments, hooks
    │   │   └── validation/           # Single-pass WorkflowDefinitionValidator
    │   ├── engine/
    │   │   ├── api/                  # WorkflowTransitionEngine, factory, config
    │   │   ├── handler/              # Start, Signal, and Timer transition handlers
    │   │   ├── policy/               # Advancer, progression, dispatch, retry, correlator
    │   │   ├── compensation/         # CompensationOrchestrator and ReverseDependencyWavePlanner
    │   │   ├── state/                # Immutable execution, node, attempt, transition records
    │   │   └── message/              # Signal, dispatch, timer, and timer intent records
    │   └── runtime/
    │       ├── port/                 # Starter, SignalIngress, TimerProcessor ports & results
    │       ├── service/              # DefaultWorkflowRuntime, loader, transition recorder
    │       ├── registry/             # InMemoryWorkflowDefinitionRegistry and catalog/validator
    │       ├── security/             # Concrete ExactMatchScopeAuthorizer
    │       └── spi/                  # persistence/, receipt/, dispatch/, timer/ SPIs
    └── test/java/io/workflow/domain/ # Unit tests for core, definition, and engine
```

## 3. Core Components & Key Classes

### Core & Definition (`core/`, `definition/`)

| Component / Class | Responsibility | Dependencies |
| :--- | :--- | :--- |
| `Workflow` & `WorkflowDefinitionKey` | Immutable `(name, definitionVersion, payloadVersion)` tuple and `(name, definitionVersion)` registry key. | `WorkflowPreconditions` |
| `RetryPolicy` | Bounded exponential/fixed backoff calculator (`DEFAULT`, `exponential`, `fixed`, `noRetry`, `delayForAttempt`). | `WorkflowPreconditions` |
| `WorkflowException` (sealed) | Permits 7 concrete domain exceptions (`Definition`, `Correlation`, `IdempotencyConflict`, `Concurrency`, `ReceiptConflict`, `Mapping`, `Authorization`). | JDK `RuntimeException` |
| `WorkflowStepDescriptor<Q, R, C>` & `CompensationSpec` | Typed step metadata (`compensable`, `subsumed`, `irreversible`, `assertion`) enforcing valid effect/compensation pairs at construction. | `WorkflowOperation`, `DescriptorCompensation`, `RetryPolicy` |
| `WorkflowBuilder<I>`, `GroupScope<I>`, `WaveScope<I>`, `StepSpec` | Fluent DSL supporting steps, parallel waves, groups, `waitFor`, `delay`, `map`, `WorkflowFragment`, and `WorkflowHookContributor`, tracking unfinished steps and causal compensation `dependsOn`. | `BuilderEntry`, `WorkflowDefinition` |
| `WorkflowDefinitionValidator` | Static single-pass validator checking unique IDs, `comp:` prefix reservation, input/output types, unconditional output reachability, parent references, and compensation DAG acyclicity. | `WorkflowNode`, `WorkflowDefinitionException` |

### Pure Transition Engine (`engine/`)

| Component / Class | Responsibility | Dependencies |
| :--- | :--- | :--- |
| `DefaultWorkflowTransitionEngine` & `WorkflowTransitionEngineFactory` | Wires and exposes `start`, `accept`, and `onTimer` over `WorkflowEngineConfig(parallelLimit)`. | `StartTransitionHandler`, `SignalTransitionHandler`, `TimerTransitionHandler` |
| `WorkflowAdvancer` & `NodeProgressionEvaluator` | Evaluates memoized `ConditionalNode` predicates, resolves `TaskNode` inputs once, executes `MapNode` inline, completes or fails the root, and drives forward/compensation dispatch. | `DefinitionIntegrityVerifier`, `ForwardDispatchStrategy`, `CompensationOrchestrator` |
| `CompensationOrchestrator` & `ReverseDependencyWavePlanner` | Rejects `IRREVERSIBLE` / orphaned `SUBSUMED_BY_PARENT` rollbacks (`NEEDS_ATTENTION`), builds reverse-blocker topological waves, and dispatches one wave at a time. | `WorkflowDefinitionValidator`, `SignalCorrelator` |
| `SignalTransitionHandler`, `TimerTransitionHandler`, `RetryScheduler`, `SignalCorrelator` | Handle messageId dedupe, stale attempts, payload checks, retry backoff timers, delay completion, and deadline escalation to `NEEDS_ATTENTION`. | `DefinitionIntegrityVerifier`, `WorkflowAdvancer`, `CompensationOrchestrator` |

### Runtime Orchestration (`runtime/`)

| Component / Class | Responsibility | Dependencies |
| :--- | :--- | :--- |
| `DefaultWorkflowRuntime` | Implements `WorkflowExecutionStarter`, `WorkflowSignalIngress`, and `WorkflowTimerProcessor`, coordinating idempotency receipts, engine transitions, persistence, and side effects. | `WorkflowDefinitionCatalog`, `WorkflowStartValidator`, `WorkflowTransitionEngine`, `WorkflowExecutionLoader`, `WorkflowTransitionRecorder`, receipt stores |
| `WorkflowExecutionLoader` & `WorkflowTransitionRecorder` | Enforces `ExactMatchScopeAuthorizer`, loads definitions/executions, suppresses no-op saves, and fans out `WorkflowDispatchPublisher` + `WorkflowTimerScheduler`. | `WorkflowExecutionRepository`, `WorkflowExecutionMetadataReader`, `ExactMatchScopeAuthorizer`, `WorkflowDispatchPublisher`, `WorkflowTimerScheduler` |
| `InMemoryWorkflowDefinitionRegistry` | Implements `WorkflowDefinitionCatalog`, `WorkflowDefinitionRegistrar`, and `WorkflowStartValidator`; throws `WorkflowDefinitionException` on duplicates or missing definitions. | `WorkflowDefinition`, `WorkflowDefinitionProvider`, `WorkflowDefinitionKey` |

## 4. Key Data Flows

### 1. DSL Materialization & Validation
1. `WorkflowBuilder.returns(outputType, resultMapper)` fails fast with `WorkflowDefinitionException` if any `.step(...)` missed `.input(...)`.
2. Appends `{name}.result` as a `MapNode` and materializes `GroupScope` / `WaveScope`: sequential compensable tasks depend on all prior compensable tasks; parallel branches receive a frozen snapshot of prior tasks so sibling branches unwind concurrently.
3. `WorkflowDefinition.of(...)` invokes `WorkflowDefinitionValidator.validateAndIndex(...)` and freezes the indexed `nodes` map.

### 2. Runtime Start, Signal & Compensation
1. `DefaultWorkflowRuntime.start(...)` validates start input, checks `WorkflowStartReceiptStore.find(callerScope, idempotencyKey)`, runs `engine.start(...)`, persists via `recorder.createAndRecord(...)`, and stores `WorkflowStartReceipt`.
2. `DefaultWorkflowRuntime.accept(...)` authorizes `callerScope`, checks `payloadVersion` and `signalReceiptStore.findByMessageId(...)`, runs `engine.accept(...)`, inserts `WorkflowSignalReceipt`, and persists via `recorder.persistIfChanged(...)`.
3. On fatal task failure, `WorkflowAdvancer.handleRootFailure(...)` waits for any in-flight `DISPATCHED` forward `TaskNode`s to finish, then `CompensationOrchestrator` dispatches reverse-dependency waves until `COMPENSATED` (or `NEEDS_ATTENTION` if irreversible/failed).

### 3. Timer Claim Handling (`onTimer`)
1. `DefaultWorkflowRuntime.onTimer(claim, now)` loads metadata/state without caller-scope check and calls `TimerTransitionHandler.onTimer(...)`.
2. `RETRY` transitions `RETRY_WAIT -> PENDING` (or `NEEDS_ATTENTION` if node deadline passed); `DELAY` synthesizes a `SUCCEEDED` `WorkflowUnit.INSTANCE` signal; `DEADLINE` synthesizes an `UNKNOWN` signal moving the execution to `NEEDS_ATTENTION`.

## 5. Architectural Patterns, Decisions & Gotchas

- **Layered Package Boundaries Inside One JAR**: `WorkflowArchitectureTest` enforces `core` <- `definition` <- `engine` <- `runtime` and pure engine determinism (no `Instant.now()`, `Clock`, `System.currentTimeMillis()`, `UUID.randomUUID()`, `Math.random()`).
- **Request & Choice Memoization**: `TaskNode.request(context)` is evaluated once on `PENDING -> ACTIVE` and cached in `NodeExecution.input()`; `ConditionalNode` decisions are memoized in `state.choices()`.
- **Gotcha — `WorkflowMappingException` Escalates to `NEEDS_ATTENTION`**: `WorkflowAdvancer` catches `WorkflowMappingException` during progression and returns a `NEEDS_ATTENTION` state instead of letting it bubble out.
- **Gotcha — Exponential Backoff Overflow Guard**: `RetryPolicy.delayForAttempt(attempt)` caps the exponent at `30` and clamps against `[initialDelay, maxDelay]`.
- **Gotcha — `InMemoryWorkflowDefinitionRegistry` Is Startup-Populated**: Backed by a plain `LinkedHashMap`; register all definitions at boot before handling traffic.
- **Gotcha — `WorkflowStartReceipt` Checks Definition Match Only**: Without input fingerprinting, reusing an `idempotencyKey` for the same `(callerScope, definitionName, definitionVersion)` replays the existing execution; reusing it for a different definition throws `WorkflowIdempotencyConflictException`.
