# Feature: Pure Java Workflow DSL & Deterministic Engine

> **System Design:** [Workflow Orchestration & Durable Saga Runtime System Design](../system-design/004-workflow_orchestration_system_design.md)

---

## 1. What & Why

### What does this feature do?

This feature provides a zero-dependency, framework-agnostic Java 21 domain-specific language (DSL) and deterministic transition engine (`workflow-domain/workflow-core`) for authoring and evaluating distributed e-commerce sagas. It enables developers to define type-safe execution graphs—including sequential steps (`SequenceNode`), conditional paths (`ConditionalNode`), parallel branches with joins (`ParallelNode`), collection mapping (`MapNode`), timers (`DelayNode`), correlated external signals (`WaitForSignalNode`), and compensating actions (`TaskNode` with compensation descriptors). The engine executes as a pure state machine driven by an explicit `Clock` / `Instant`, with reverse-dependency compensation planning upon task failures.

### Why is it needed?

Multi-step e-commerce workflows (e.g., product creation across catalog, inventory, and pricing) require coordinating operations across isolated service schemas without distributed two-phase commit (2PC) locks. Previous sequential-only implementations could not support parallel operations, lacked compile-time graph validation, and suffered from unpredictable, unmanaged rollbacks during partial failures. This feature guarantees that all workflows are statically validated before registration, transition deterministically without side-effects in the engine, and execute compensations in strict reverse dependency order.

### What's in scope / out of scope?

| In Scope | Out of Scope |
|:---------|:-------------|
| Pure Java 21 DSL in `workflow-domain/workflow-core` (`WorkflowBuilder`, `sequence`, `parallel`, `choice`, `delay`, `waitForSignal`, `map`, `task`) | Runtime visual workflow modelers or BPMN XML authoring |
| Statically compiled graph validation (`WorkflowDefinitionValidator`: reachability, duplicate node IDs, join validity, cycle detection) | Dynamic runtime graph modification or arbitrary looping |
| Pure, deterministic state machine (`DefaultWorkflowTransitionEngine`) evaluated against an explicit `Instant` | System clock reads (`Instant.now()`) inside the transition engine |
| Dependency-aware compensation planning (`io.workflow.domain.engine.compensation`) computing reverse topological rollbacks | Direct database access, Spring, JPA, or outbox I/O inside `workflow-domain` |
| Participant handler contracts & step receipt SPIs in `workflow-domain/workflow-participant` | Network transport protocols or HTTP/JSON serialization formats |

---

## 2. Acceptance Criteria

> This feature is **done** when all criteria below pass. Each criterion is strictly testable.

| # | Criteria | How to Verify |
|:--|:---------|:--------------|
| AC-1 | The workflow DSL **MUST** validate graphs during registration (`WorkflowDefinitionValidator`), rejecting duplicate node IDs, unreachable nodes, unhandled choice outputs, and invalid/cyclic structures. | Unit tests in `workflow-domain/workflow-core` and `workflow-testkit` asserting `WorkflowDefinitionException` on invalid graphs. |
| AC-2 | The transition engine **MUST** be pure and deterministic, producing identical transitions and dispatch intents given identical state, input, and `Instant` timestamps. | Deterministic tests via `WorkflowTestHarness` in `workflow-domain/workflow-testkit`. |
| AC-3 | Parallel branches **MUST** execute with isolated branch snapshots, and parallel joins **MUST** combine branch outputs only after all selected branches succeed. | `WorkflowRuntimeContractTest` and `workflow-core` engine tests verifying branch output combination and join progression. |
| AC-4 | When a task fails and retries are exhausted, the engine **MUST** transition to `COMPENSATING` and dispatch compensation operations in reverse topological order for completed predecessor tasks. | Engine and harness tests verifying reverse dependency compensation ordering. |
| AC-5 | Cooperative cancellation **MUST** prevent new forward tasks from starting while allowing in-flight operations to settle or trigger backward compensation. | Engine tests verifying cancellation transitions and terminal settlement. |
| AC-6 | Production modules in `workflow-domain` (`io.workflow.domain.*`) **MUST** depend exclusively on `java..` and `io.workflow.domain..` with zero third-party libraries (no Spring, JPA, or Jackson). | ArchUnit test `WorkflowArchitectureTest` in `workflow-domain/workflow-testkit` asserting zero external dependencies and acyclic module boundaries. |

---

## 3. Solution Design

### How does this feature work?

> A developer declares an immutable `WorkflowDefinition` using `WorkflowBuilder`. When an execution event occurs, `DefaultWorkflowTransitionEngine` evaluates the current `WorkflowExecutionState` against the definition and explicit timestamp, producing a transition with updated state, outgoing task dispatches, and timer intents.

```mermaid
flowchart LR
    DSL["WorkflowBuilder\n(Typed Java DSL)"] --> Def["WorkflowDefinition\n(Validated Graph)"]
    Def --> Engine["WorkflowTransitionEngine\n(Pure State Machine)"]
    Clock["Explicit Clock\n(Instant now)"] --> Engine
    Event["Start / Signal / Timer"] --> Engine
    Engine --> Transition["Transition Result\n(State + Dispatches + Timers)"]
```

### Key Design Decisions

| Decision | Choice | Rationale |
|:---------|:-------|:----------|
| **Framework Independence** | Pure Java 21 Standard Library (`io.workflow.domain`) | Guarantees fast unit tests, zero third-party framework lock-in, and strict immutability. |
| **Deterministic Transitions** | Explicit Timestamp Ingestion | Eliminates flaky time-dependent tests and makes every state transition reproducible during audit or replay. |
| **Compensation Strategy** | Reverse Topological Order | Ensures dependent resources are rolled back before parent resources. |

---

## 4. Implementation Specifications

> Technical blueprints and files for this feature:

### Domain & Engine Models (`workflow-domain/workflow-core`)
- Pure Java Workflow DSL Builder: [WorkflowBuilder.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/workflow-domain/workflow-core/src/main/java/io/workflow/domain/definition/dsl/WorkflowBuilder.java)
- Workflow Definition & Validation: [WorkflowDefinition.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/workflow-domain/workflow-core/src/main/java/io/workflow/domain/definition/model/WorkflowDefinition.java), [WorkflowDefinitionValidator.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/workflow-domain/workflow-core/src/main/java/io/workflow/domain/definition/validation/WorkflowDefinitionValidator.java)
- Immutable Execution State: [WorkflowExecutionState.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/workflow-domain/workflow-core/src/main/java/io/workflow/domain/engine/state/WorkflowExecutionState.java)
- Deterministic Transition Engine: [WorkflowTransitionEngine.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/workflow-domain/workflow-core/src/main/java/io/workflow/domain/engine/api/WorkflowTransitionEngine.java), [DefaultWorkflowTransitionEngine.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/workflow-domain/workflow-core/src/main/java/io/workflow/domain/engine/api/DefaultWorkflowTransitionEngine.java)
- Architecture & Contract Verification: [WorkflowArchitectureTest.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/workflow-domain/workflow-testkit/src/test/java/io/workflow/domain/testkit/WorkflowArchitectureTest.java)

### Tech Specs (Technology Decisions & Rules)
- Primary Framework Tech Spec: [Custom Ecommerce Workflow Orchestration Framework](../spec/system/workflow-framework-tech-spec.md)
