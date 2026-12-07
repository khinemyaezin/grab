# Tech Spec: Workflow Deterministic Transition Engine & Compensation Planner

- **Summary:** Pure, side-effect-free state machine (`WorkflowTransitionEngine`), transition handlers, progression policies, and reverse-dependency `CompensationOrchestrator` in `io.workflow.domain.engine`.
- **Type:** Architecture Pattern
- **Feature Spec:** [Standalone Headless Workflow Service & Contracts](../../features/feat_014-headless-workflow-runtime-and-port-protocol.md)

---

## 1. Problem & Decision

### What breaks without this?

Embedding database writes, outbox publishing, or `Instant.now()` inside workflow transition logic makes state evaluation non-deterministic, impossible to unit test without mocks, and prone to partial side-effects when optimistic locking retries occur. Without a dedicated reverse-dependency compensation planner, multi-branch failures roll back steps in arbitrary order.

### Decision

| Option | Decision | Why |
|:-------|:---------|:----|
| **Pure Functional Transition Engine (`WorkflowTransitionEngine`)** | **Adopted** | Accepts `(definition, state, event, Instant now)` and returns an immutable `WorkflowTransition` containing updated state, dispatch intents, and timer intents with zero I/O. |
| **Stateful Side-Effecting Engine** | **Rejected** | Couples state evaluation to JPA/outbox I/O and prevents deterministic replay. |
| **Batch Unordered Rollback** | **Rejected** | Risks compensating parent resources before dependent child resources are rolled back. |

### Trade-offs

| Benefits | Trade-offs |
|:-----------|:-------------|
| **100% Deterministic Replay:** Identical inputs and `Instant` timestamps always yield identical `WorkflowTransition` outputs. | **Runtime Coordinator Required:** A separate runtime layer (`DefaultWorkflowRuntime`) must persist the transition and emit intents. |
| **Wave-Based Reverse Compensation:** `ReverseDependencyWavePlanner` computes reverse topological waves of completed compensable nodes. | **Explicit Intent Modeling:** Every side-effect (task dispatch, timer schedule) must be represented as `WorkflowDispatch` or `WorkflowTimerIntent`. |

---

## 2. How It Works

### Core Concept

`WorkflowTransitionEngineFactory.create()` assembles `DefaultWorkflowTransitionEngine` from three transition handlers: `StartTransitionHandler`, `SignalTransitionHandler`, and `TimerTransitionHandler`. Each handler coordinates pure policies (`DefinitionIntegrityVerifier`, `ForwardDispatchStrategy`, `NodeProgressionEvaluator`, `RetryScheduler`, `SignalCorrelator`, `WorkflowAdvancer`) and `CompensationOrchestrator` to produce an immutable `WorkflowTransition`.

```mermaid
flowchart TD
    Input["Start / WorkflowSignal / WorkflowTimer + Instant now"] --> Engine["DefaultWorkflowTransitionEngine"]
    Engine --> Handlers["Start / Signal / Timer TransitionHandlers"]
    Handlers --> Policies["Policies\n(Advancer, Correlator, RetryScheduler)"]
    Handlers --> Comp["CompensationOrchestrator\n(ReverseDependencyWavePlanner)"]
    Policies --> Result["WorkflowTransition\n(New State + Dispatches + TimerIntents)"]
    Comp --> Result
```

### Subpackage Responsibilities

| Subpackage | Key Types | Role |
|:-----------|:----------|:-----|
| **`api`** | `WorkflowTransitionEngine`, `DefaultWorkflowTransitionEngine`, `WorkflowTransitionEngineFactory` | Public engine entry points (`start`, `accept`, `onTimer`). |
| **`handler`** | `StartTransitionHandler`, `SignalTransitionHandler`, `TimerTransitionHandler` | Evaluates start, signal, and timer triggers against current execution state. |
| **`policy`** | `DefinitionIntegrityVerifier`, `ForwardDispatchStrategy`, `NodeProgressionEvaluator`, `RetryScheduler`, `SignalCorrelator`, `WorkflowAdvancer` | Enforces definition integrity, correlates incoming signals, schedules retries via `RetryPolicy`, and advances DAG nodes. |
| **`compensation`** | `CompensationOrchestrator`, `CompensationPlan`, `CompensationAction`, `ReverseDependencyWavePlanner` | Builds and advances reverse-dependency compensation waves when forward execution fails. |
| **`message`** | `WorkflowDispatch`, `WorkflowSignal`, `WorkflowTimer`, `WorkflowTimerIntent` | Immutable input/output command and intent records for the engine. |
| **`state`** | `WorkflowExecutionState`, `NodeExecution`, `NodeAttempt`, `ExecutionStateUpdater`, `WorkflowTransition` | Immutable execution snapshots and transition output containers. |

---

## 3. How We Use It

### Architectural Rules

1. Classes in `io.workflow.domain.engine..` **MUST NOT** depend on `runtime..`, `participant..`, or any third-party library (`WorkflowArchitectureTest`).
2. Engine handlers and policies **MUST NOT** perform I/O, call `Instant.now()`, or mutate caller-supplied state objects in place.
3. All node progression and retry scheduling **MUST** return `WorkflowDispatch` and `WorkflowTimerIntent` records inside `WorkflowTransition` rather than dispatching directly.
4. Compensation **MUST** execute through `CompensationOrchestrator` and `ReverseDependencyWavePlanner` so dependent steps compensate before their predecessors.

### Source Location
- Package root: [io.workflow.domain.engine](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/workflow-domain/workflow-core/src/main/java/io/workflow/domain/engine)
