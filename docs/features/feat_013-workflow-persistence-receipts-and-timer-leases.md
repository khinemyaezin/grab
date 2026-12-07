# Feature: Multi-Schema Persistence, Receipts & Timer Leases

> **System Design:** [Workflow Orchestration & Durable Saga Runtime System Design](../system-design/004-workflow_orchestration_system_design.md)

---

## 1. What & Why

### What does this feature do?

This feature implements the durable relational persistence layer for the workflow orchestration engine in `workflow-infrastructure` backed by the dedicated PostgreSQL schema `workflows` in `workflow-service`. It provides typed JSON snapshot serialization (`WorkflowSnapshotCodec`, `JacksonWorkflowPayloadCodec`), idempotency receipts for start requests (`workflow_start_receipt`), signal deduplication receipts (`workflow_signal_receipt`), participant step receipts (`WorkflowStepReceipt`), transactional outbox dispatch (`workflow_outbox_events`), and pessimistic lease-based timer scheduling (`workflow_timer`) without native SQL queries.

### Why is it needed?

Distributed e-commerce sagas span multiple asynchronous steps and can run over minutes or hours. In-memory state cannot survive service restarts or cluster failovers, and network retries risk executing operations multiple times. This feature guarantees that workflow executions, node attempts, receipts, and outbox dispatches commit atomically in PostgreSQL, enforces idempotency across starts, signals, and participant steps, and provides race-free timer execution using JPA pessimistic write locks without external distributed locking services like Redis or Zookeeper.

### What's in scope / out of scope?

| In Scope | Out of Scope |
|:---------|:-------------|
| Dedicated PostgreSQL schema `workflows` managed by `workflowsFlyway` (`V1__workflow_schema.sql`) | Cross-schema foreign keys or joins to other service databases/schemas |
| JPA entities and Spring Data JPA repositories using derived queries and JPQL only | Native SQL queries (`nativeQuery = true`) in persistence repositories |
| Start receipts (`caller_scope`, `idempotency_key`), signal receipts (`transport_message_id`), and participant step receipts | In-memory only caching layers or unpersisted state machines |
| Typed JSON snapshot serialization for inputs, outputs, choices, and accepted signals | Unstructured, untyped String-to-String context maps |
| Pessimistic row-level timer claiming (`@Lock(LockModeType.PESSIMISTIC_WRITE)`, `claim_token`, `lease_expires_at`) | External distributed lock managers (e.g., Redis, Consul, Zookeeper) |
| Transactional outbox table (`workflow_outbox_events`) and `shedlock` committed/managed in `workflows` | Dual-write direct message broker publishing outside local database transactions |

---

## 2. Acceptance Criteria

> This feature is **done** when all criteria below pass. Each criterion is strictly testable.

| # | Criteria | How to Verify |
|:--|:---------|:--------------|
| AC-1 | Storing start receipts **MUST** enforce primary-key uniqueness on `(caller_scope, idempotency_key)`, returning the existing `execution_id` for duplicate starts and throwing `WorkflowIdempotencyConflictException` on mismatched definition/version conflicts. | `JpaWorkflowExecutionStoreTest` and `WorkflowRuntimeHttpAdapterTest` verifying idempotent start replay and conflict handling. |
| AC-2 | Storing signal receipts **MUST** enforce primary-key uniqueness on `transport_message_id` and track `disposition` (`RECEIVED`, `PROCESSED`, `REJECTED`) and `outcome` (`SUCCEEDED`, `FAILED`, `UNKNOWN`). | Persistence and runtime tests verifying signal deduplication and receipt state transitions. |
| AC-3 | All Spring Data JPA repositories in `workflow-infrastructure` **MUST NOT** use native queries (`@Query(nativeQuery = true)`). Derived queries or JPQL must be used exclusively. | Architecture tests (`ServiceArchitectureTest` / repository inspection) asserting zero native queries. |
| AC-4 | Typed execution state snapshots (inputs, outputs, choices, accepted signals) **MUST** survive round-trip Jackson serialization/deserialization without data loss or type corruption. | `WorkflowSnapshotCodecTest` and Testcontainers PostgreSQL `JpaWorkflowExecutionStoreTest` asserting snapshot equality. |
| AC-5 | Due timers **MUST** be claimed using pessimistic write locks (`claim_token` and `lease_expires_at`); expired leases from crashed workers **MUST** be safely reclaimable by surviving workers. | `JpaWorkflowTimerScheduler` unit/integration tests verifying `SCHEDULED -> CLAIMED -> FIRED` and expired lease reclaim. |
| AC-6 | Every workflow state mutation, node update, receipt insert, and outbox dispatch event **MUST** commit atomically inside `@WorkflowTransactional`. | Testcontainers PostgreSQL integration tests verifying atomic rollback on persistence failure. |

---

## 3. Solution Design

### How does this feature work?

> When a workflow command or signal is processed, `JpaWorkflowExecutionStore` and receipt stores persist state within the `workflows` schema. State snapshots are serialized into typed JSON columns, receipts guard against duplicates, and `OutboxWorkflowDispatchPublisher` writes `WorkflowTaskDispatchEvent` entries to `workflow_outbox_events` in the same database transaction.

```mermaid
flowchart LR
    Op["Workflow Operation\n(Start / Signal / Timer)"] --> JpaStore["JpaWorkflowExecutionStore"]
    JpaStore --> Codec["WorkflowSnapshotCodec\n(Jackson Serialization)"]
    Codec --> Entities["JPA Entities\n(Execution, Nodes, Receipts, Timers)"]
    Entities --> DB[("PostgreSQL\nSchema 'workflows'")]
    JpaStore --> Outbox["OutboxWorkflowDispatchPublisher\n(workflow_outbox_events)"]
    Outbox --> DB
```

### Key Design Decisions

| Decision | Choice | Rationale |
|:---------|:-------|:----------|
| **Schema Isolation** | Dedicated `workflows` Database & Schema | Conforms to database-per-service isolation, preventing connection pool starvation and cross-domain coupling. |
| **Pessimistic Timer Leases** | JPA `@Lock(LockModeType.PESSIMISTIC_WRITE)` with Expiration | Eliminates external lock managers while preventing concurrent worker double-firing. |
| **Derived JPA Queries** | No Native SQL Queries | Enforces repository architectural invariants (R11/R20) and Testcontainers PostgreSQL portability. |
| **Typed Snapshot Serialization** | `JacksonWorkflowPayloadCodec` & `WorkflowSnapshotCodec` | Preserves polymorphic node execution outputs and typed inputs across persistence boundaries. |

---

## 4. Implementation Specifications

> Technical blueprints and files for this feature:

### Schema & Persistence (`workflow-service` & `workflow-infrastructure`)
- Flyway Migration Schema: [V1__workflow_schema.sql](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/service/workflow/workflow-service/src/main/resources/db/migration/workflows/V1__workflow_schema.sql)
- JPA Execution Store Adapter: [JpaWorkflowExecutionStore.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/workflow-infrastructure/src/main/java/com/grab/workflow/infrastructure/adapter/JpaWorkflowExecutionStore.java)
- Pessimistic Timer Lease Scheduler: [JpaWorkflowTimerScheduler.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/workflow-infrastructure/src/main/java/com/grab/workflow/infrastructure/service/JpaWorkflowTimerScheduler.java)
- Outbox Dispatch Publisher: [OutboxWorkflowDispatchPublisher.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/workflow-infrastructure/src/main/java/com/grab/workflow/infrastructure/service/OutboxWorkflowDispatchPublisher.java)
- Retention Cleaner: [WorkflowRetentionCleaner.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/workflow-infrastructure/src/main/java/com/grab/workflow/infrastructure/service/WorkflowRetentionCleaner.java)

### Tech Specs (Technology Decisions & Rules)
- Dedicated Persistence Tech Spec: [Workflow Persistence, Receipts & Timer Leases Tech Spec](../spec/system/workflow-persistence-and-timer-leases-tech-spec.md)
- Primary Framework Tech Spec: [Custom Ecommerce Workflow Orchestration Framework](../spec/system/workflow-framework-tech-spec.md)
