# Tech Spec: Workflow Core Primitives, Statuses & Retry Policies

- **Summary:** Zero-dependency foundational types, lifecycle enums, retry backoff policies, preconditions, and typed exceptions in `io.workflow.domain.core`.
- **Type:** Architecture Pattern
- **Feature Spec:** [Standalone Headless Workflow Service & Contracts](../../features/feat_014-headless-workflow-runtime-and-port-protocol.md)

---

## 1. Problem & Decision

### What breaks without this?

If workflow statuses, retry calculations, and failure classifications are duplicated across definition, engine, runtime, and infrastructure modules, state transitions drift and error handling becomes inconsistent. Coupling core primitives to Spring or Jackson forces heavy framework dependencies into pure unit tests and breaks clean hexagonal boundaries.

### Decision

| Option | Decision | Why |
|:-------|:---------|:----|
| **Dedicated `io.workflow.domain.core` Base Package** | **Adopted** | Establishes a single acyclic foundation for `definition`, `engine`, `runtime`, and `participant` using only Java 21 standard library types. |
| **Raw Strings & Generic `RuntimeException`** | **Rejected** | Allows invalid statuses, untyped failure handling, and ambiguous exception translation at HTTP/event boundaries. |
| **Spring / Jackson Annotations in Core Types** | **Rejected** | Violates `WorkflowArchitectureTest` zero-third-party dependency invariant. |

### Trade-offs

| Benefits | Trade-offs |
|:-----------|:-------------|
| **Acyclic Shared Kernel:** All higher workflow packages (`definition`, `engine`, `runtime`, `participant`) share one canonical vocabulary. | **Explicit Adapter Mapping:** Infrastructure and HTTP layers must map core enums and exceptions rather than serializing them directly with framework annotations. |
| **Deterministic Retry Math:** `RetryPolicy` encapsulates bounded exponential/fixed backoff without external retry libraries. | **Static Policy Shapes:** Custom jitter or dynamic external backoff strategies require extending `RetryPolicy`. |

---

## 2. How It Works

### Core Concept

`io.workflow.domain.core` sits at the base of the `workflow-core` dependency DAG. It defines immutable identity keys (`Workflow`, `WorkflowDefinitionKey`, `WorkflowUnit`), lifecycle state enums (`ExecutionStatus`, `NodeExecutionStatus`, `SignalDisposition`, `WorkflowPhase`, `WorkflowSignalOutcome`, `TimerPurpose`, `WorkflowFailureClassification`), bounded `RetryPolicy` records, `WorkflowPreconditions` guards, and the sealed-style `WorkflowException` hierarchy.

```mermaid
flowchart TD
    Core["io.workflow.domain.core\n(Statuses, RetryPolicy, Exceptions, Identity)"]
    Def["io.workflow.domain.definition"] --> Core
    Eng["io.workflow.domain.engine"] --> Core
    Run["io.workflow.domain.runtime"] --> Core
    Part["io.workflow.domain.participant"] --> Core
```

### Key Primitives

| Subpackage | Key Types | Purpose |
|:-----------|:----------|:--------|
| **`identity`** | `Workflow`, `WorkflowDefinitionKey`, `WorkflowUnit` | Immutable workflow definition identifiers and unit marker type. |
| **`status`** | `ExecutionStatus`, `NodeExecutionStatus`, `SignalDisposition`, `TimerPurpose`, `WorkflowPhase`, `WorkflowSignalOutcome`, `WorkflowFailureClassification` | Canonical state machine and signal/timer lifecycle enums (including `ExecutionStatus.isTerminal()`). |
| **`retry`** | `RetryPolicy` | Immutable record supporting `exponential(...)`, `fixed(...)`, `noRetry()`, `DEFAULT`, and deterministic `delayForAttempt(int)`. |
| **`exception`** | `WorkflowException` and 7 typed subclasses | Typed domain failures (`WorkflowDefinitionException`, `WorkflowIdempotencyConflictException`, `WorkflowConcurrencyException`, `WorkflowCorrelationException`, `WorkflowAuthorizationException`, `WorkflowMappingException`, `WorkflowReceiptConflictException`). |
| **`validation`** | `WorkflowPreconditions` | Null, blank-text, and positive-number validation helpers. |

### Execution Lifecycle (`ExecutionStatus`)

```mermaid
stateDiagram-v2
    [*] --> RUNNING : Start
    RUNNING --> WAITING : Dispatched / Timer Scheduled
    WAITING --> RUNNING : Signal / Timer Fired
    RUNNING --> COMPENSATING : Failure / Cancel
    WAITING --> COMPENSATING : Failure / Cancel
    COMPENSATING --> COMPENSATED : Compensation Succeeded
    RUNNING --> COMPLETED : All Nodes Succeeded
    RUNNING --> FAILED : Unrecoverable Failure
    WAITING --> NEEDS_ATTENTION : Retries Exhausted / Manual Intervention
    COMPLETED --> [*]
    COMPENSATED --> [*]
    FAILED --> [*]
    NEEDS_ATTENTION --> [*]
```

---

## 3. How We Use It

### Architectural Rules

1. Classes in `io.workflow.domain.core..` **MUST NOT** depend on `io.workflow.domain.definition..`, `engine..`, `runtime..`, `participant..`, or any third-party library (`WorkflowArchitectureTest`).
2. All workflow modules **MUST** use `ExecutionStatus`, `NodeExecutionStatus`, `WorkflowPhase`, and `WorkflowSignalOutcome` rather than raw string literals.
3. Retry delays **MUST** be computed via `RetryPolicy.delayForAttempt(int)` rather than ad-hoc backoff math.
4. Callers and adapters **MUST** translate `WorkflowException` subclasses into appropriate HTTP `ProblemDetail` or retry/DLQ dispositions without losing failure classification.

### Source Location
- Package root: [io.workflow.domain.core](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/workflow-domain/workflow-core/src/main/java/io/workflow/domain/core)
