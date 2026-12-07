# Tech Spec: Workflow Definition DSL, Nodes & Graph Validation

- **Summary:** Pure Java 21 typed DSL (`WorkflowBuilder`), sealed `WorkflowNode` AST, compensation descriptors, and static `WorkflowDefinitionValidator` in `io.workflow.domain.definition`.
- **Type:** Architecture Pattern
- **Feature Spec:** [Standalone Headless Workflow Service & Contracts](../../features/feat_014-headless-workflow-runtime-and-port-protocol.md)

---

## 1. Problem & Decision

### What breaks without this?

Untyped workflow definitions built from string maps or external XML/YAML files fail at runtime with missing step keys, broken branch joins, or cyclic compensation dependencies. Without compile-time payload typing and upfront graph validation, invalid workflows reach production and fail mid-saga.

### Decision

| Option | Decision | Why |
|:-------|:---------|:----|
| **Typed Java DSL + Sealed `WorkflowNode` AST** | **Adopted** | Provides compile-time input/output type safety, composable `WorkflowFragment`s, and exhaustive pattern matching over node types. |
| **Untyped String/Map Step Definitions** | **Rejected** | Defers structural and type errors to runtime execution. |
| **External BPMN / XML Definitions** | **Rejected** | Introduces parser complexity and separates workflow structure from Java domain payload types. |

### Trade-offs

| Benefits | Trade-offs |
|:-----------|:-------------|
| **Upfront Graph Safety:** `WorkflowDefinitionValidator` catches duplicate IDs, invalid references, and structural errors at build/registration time. | **Static Graphs:** Workflow topology is fixed per `(name, version)` and cannot mutate dynamically at runtime. |
| **Composable Fragments:** `WorkflowFragment` and `WorkflowHookContributor` allow modular reuse across domain definitions. | **Code-First Authoring:** Adding or changing a workflow definition requires a code deployment with a new `definitionVersion`. |

---

## 2. How It Works

### Core Concept

Authors construct an immutable `WorkflowDefinition<I, O>` using `WorkflowBuilder` and scoped builders (`WorkflowScope`, `SequentialScope`, `ParallelScope`, `GroupScope`, `WaveScope`). Each step is backed by a `WorkflowStepDescriptor` declaring its `WorkflowOperation`, input/output types, `RetryPolicy`, and optional `DescriptorCompensation`. The resulting tree of sealed `WorkflowNode` records is validated by `WorkflowDefinitionValidator` before execution.

```mermaid
flowchart LR
    Builder["WorkflowBuilder & Scopes\n(Sequential / Parallel / Wave / Group)"] --> Nodes["Sealed WorkflowNode AST\n(Task, Sequence, Parallel, Map, Delay, WaitForSignal)"]
    Nodes --> Validator["WorkflowDefinitionValidator"]
    Validator --> Def["Immutable WorkflowDefinition<I, O>"]
```

### Node & Model Catalog

| Subpackage | Key Types | Role |
|:-----------|:----------|:-----|
| **`dsl`** | `WorkflowBuilder`, `WorkflowScope`, `SequentialScope`, `ParallelScope`, `GroupScope`, `WaveScope`, `StepSpec`, `WorkflowFragment`, `WorkflowHookContributor` | Fluent, type-safe DSL for assembling sequential, parallel, conditional, map, delay, and signal-wait flows. |
| **`node`** | `WorkflowNode` (sealed), `TaskNode`, `SequenceNode`, `ParallelNode`, `MapNode`, `WaitForSignalNode`, `DelayNode`, `ConditionalNode` | Immutable AST nodes representing executable workflow control structures. |
| **`model`** | `WorkflowDefinition`, `WorkflowStepDescriptor`, `WorkflowOperation`, `StepContext`, `StepRef`, `TaskEffect`, `TaskCompensationMode`, `CompensationDefinition`, `CompensationInput`, `CompensationSpec`, `DescriptorCompensation` | Definition metadata, step input mappers (`StepContext`), and forward/compensation contracts. |
| **`validation`** | `WorkflowDefinitionValidator` | Static graph validator verifying node IDs, structure, and definition integrity prior to registration. |

---

## 3. How We Use It

### Architectural Rules

1. Classes in `io.workflow.domain.definition..` **MUST NOT** depend on `engine..`, `runtime..`, `participant..`, or any third-party library (`WorkflowArchitectureTest`).
2. Every `WorkflowDefinition` **MUST** pass `WorkflowDefinitionValidator` during construction/registration; invalid graphs **MUST** throw `WorkflowDefinitionException`.
3. Every `TaskNode` with side effects **MUST** explicitly declare its `TaskCompensationMode` and `DescriptorCompensation` (compensable or non-compensable).
4. Definition updates that alter node structure or payload schemas **MUST** increment `definitionVersion` rather than mutating an existing version in place.

### Source Location
- Package root: [io.workflow.domain.definition](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/workflow-domain/workflow-core/src/main/java/io/workflow/domain/definition)
