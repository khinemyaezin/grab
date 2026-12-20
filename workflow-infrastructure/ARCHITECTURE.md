# `workflow-infrastructure` Architecture

## 1. System Overview & Tech Stack

`workflow-infrastructure` is the shared Spring Data JPA, Jackson, and transactional-outbox adapter library implementing the outbound SPIs of `workflow-core` (`io.workflow.domain.runtime.spi.*`) and `workflow-participant` (`io.workflow.domain.participant.receipt.*`). It persists workflow execution/node snapshots, enforces PostgreSQL idempotency receipts and timer leases, bridges pure `workflow-domain` messages to `framework`'s `Event` outbox, and executes participant steps inside isolated transactions.

- **Language & Build**: Java 21 (`jar` packaging), `com.coolstuff.ecommerce.grab:workflow-infrastructure:0.0.1`
- **Core Domain SDK**: `io.workflow.domain:workflow-core`, `io.workflow.domain:workflow-participant` (`1.0.0-SNAPSHOT`), `workflow-testkit` (test)
- **Persistence & Messaging**: Spring Boot Data JPA, PostgreSQL (`42.7.12` test), Hibernate `@Version` + `PESSIMISTIC_WRITE` (`SKIP LOCKED` on timer claims), `outbox-infrastructure`, `framework` (`DomainEventProducer`, `Id`, `Loggers`)
- **Serialization & Testing**: Jackson (`jackson-databind`, `jackson-datatype-jsr310`), Lombok (optional), JUnit 5, Spring Boot Test, PostgreSQL Testcontainers

```mermaid
flowchart LR
    CORE["workflow-core SPIs\n(ExecutionRepo, Receipts, Timer, Dispatch)"]
    PART["workflow-participant\n(StepHandlers, Receipt SPIs, Wire Messages)"]

    subgraph INFRA["workflow-infrastructure"]
        CFG["WorkflowInfraConfig"]
        EXEC["JpaWorkflowExecutionStore\n+ WorkflowSnapshotCodec"]
        RCPT["JpaWorkflowStartReceiptStore\nJpaWorkflowSignalReceiptStore"]
        TIMER["JpaWorkflowTimerScheduler"]
        OUT["OutboxWorkflowDispatchPublisher\n+ WorkflowOutboxEvent"]
        CODEC["JacksonWorkflowPayloadCodec\n(+ WorkflowPayloadJacksonModule)"]
        P_EXEC["WorkflowStepDispatchExecutor\n+ WorkflowStepDispatchListener"]
        P_RCPT["JpaWorkflowStepReceiptStore\n+ WorkflowStepReceiptRetention"]
        CLEAN["WorkflowRetentionCleaner"]
    end

    PG[("PostgreSQL\n(workflow_*, *_step_receipt)")]
    OUTBOX["DomainEventProducer\n(outbox-infrastructure)"]

    CORE -. implemented by .-> EXEC & RCPT & TIMER & OUT
    PART -. implemented/used by .-> P_EXEC & P_RCPT
    EXEC --> CODEC
    OUT --> CODEC
    P_EXEC --> CODEC
    EXEC & RCPT & TIMER & CLEAN & P_RCPT --> PG
    OUT & P_EXEC --> OUTBOX
```

## 2. Directory Structure

```text
workflow-infrastructure/
├── pom.xml                           # Spring JPA, Jackson, and workflow-domain dependencies
└── src/
    ├── main/java/com/grab/workflow/infrastructure/
    │   ├── adapter/                  # JPA execution and receipt store SPI adapters
    │   ├── config/                   # Spring @Configuration exposing infra beans
    │   ├── entity/                   # JPA entities for executions, nodes, receipts, timers
    │   ├── event/                    # Framework Event wrappers around wire messages
    │   ├── outbox/                   # WorkflowOutboxEvent JPA entity extending outbox base
    │   ├── participant/              # Participant step executor, listener, receipt store/retention
    │   ├── repository/jpa/           # Spring Data JPA interfaces with pessimistic locks
    │   ├── serialization/            # Jackson payload codec, Id module, snapshot restorer
    │   └── service/                  # Timer scheduler/lease store, outbox publisher, cleaner
    └── test/java/com/grab/workflow/infrastructure/
        ├── participant/              # Step executor classification and idempotency tests
        ├── repository/jpa/           # PostgreSQL Testcontainers execution store tests
        ├── serialization/            # Snapshot serialization and restoration round-trip tests
        └── service/                  # Retention cleaner FK deletion order tests
```

## 3. Core Components & Key Classes

### Execution, Receipts & Serialization (`adapter/`, `serialization/`, `entity/`, `repository/jpa/`)

| Component / Class | Responsibility | Dependencies |
| :--- | :--- | :--- |
| `JpaWorkflowExecutionStore` | Implements `WorkflowExecutionRepository` and `WorkflowExecutionMetadataReader` with pessimistic row locking on reads and optimistic `@Version` + `transitionRevision` checks on saves. | `WorkflowExecutionJpaRepository`, `WorkflowNodeExecutionJpaRepository`, `WorkflowStartReceiptJpaRepository`, `JacksonWorkflowPayloadCodec`, `WorkflowSnapshotCodec` |
| `WorkflowSnapshotCodec` | Rehydrates `WorkflowExecutionState` from `WorkflowExecutionEntity` + `WorkflowNodeExecutionEntity` rows, rebuilding compensation inputs and verifying JSON consistency via `JsonNode`. | `JacksonWorkflowPayloadCodec`, `WorkflowDefinition`, `WorkflowExecutionEntity`, `WorkflowNodeExecutionEntity` |
| `JacksonWorkflowPayloadCodec` & `WorkflowPayloadJacksonModule` | Serializes/deserializes typed payloads using `STRICT_DUPLICATE_DETECTION`, ISO-8601 dates, and custom `Id`/`CommonId` string conversion. | Jackson `ObjectMapper`, `JavaTimeModule`, `Id`, `CommonId` |
| `JpaWorkflowStartReceiptStore` & `JpaWorkflowSignalReceiptStore` | Implement `WorkflowStartReceiptStore` and `WorkflowSignalReceiptStore`, translating PostgreSQL unique-key collisions (`23505`) via `WorkflowReceiptInsert` into `WorkflowReceiptConflictException`. | `WorkflowStartReceiptJpaRepository`, `WorkflowSignalReceiptJpaRepository`, `EntityManager`, `WorkflowReceiptInsert` |
| `WorkflowExecutionJpaRepository` & `WorkflowTimerJpaRepository` | Spring Data JPA repositories using JPQL constructor projection (`findMetadata`) and `LockModeType.PESSIMISTIC_WRITE` (`findForTransition`, `findByStatusAndDueAtLessThanEqualOrderByDueAtAsc`, `findByIdForUpdate`). | `WorkflowExecutionEntity`, `WorkflowTimerEntity` |

### Outbox, Timers, Retention & Config (`service/`, `event/`, `outbox/`, `config/`)

| Component / Class | Responsibility | Dependencies |
| :--- | :--- | :--- |
| `OutboxWorkflowDispatchPublisher` | Implements `WorkflowDispatchPublisher` by serializing `dispatch.input()` and producing `WorkflowTaskDispatchEvent`s to aggregate type `"workflow"`. | `DomainEventProducer`, `JacksonWorkflowPayloadCodec`, `WorkflowTaskDispatchEvent` |
| `WorkflowTaskDispatchEvent` & `WorkflowTaskOutcomeEvent` | Implement `com.grab.framework.domain.Event` and convert to/from pure `WorkflowTaskDispatchMessage` and `WorkflowTaskOutcomeMessage`. | `WorkflowTaskDispatchMessage`, `WorkflowTaskOutcomeMessage`, `Event` |
| `WorkflowOutboxEvent` | Concrete JPA outbox entity mapped to `workflow_outbox_events`. | `JpaOutboxEventEntity` |
| `JpaWorkflowTimerScheduler` | Implements `WorkflowTimerScheduler` and `WorkflowTimerLeaseStore`, deduplicating scheduled timers, claiming due/expired leases with `UUID` tokens, verifying lease ownership, and marking timers `FIRED`. | `WorkflowTimerJpaRepository` |
| `WorkflowRetentionCleaner` | Deletes expired `COMPLETED` and `COMPENSATED` executions older than `retention` in bounded `REQUIRES_NEW` batches obeying FK order. | All 5 workflow JPA repositories, `PlatformTransactionManager` |
| `WorkflowInfraConfig` | Wires `JacksonWorkflowPayloadCodec`, `JpaWorkflowExecutionStore`, `WorkflowStartReceiptStore`, `WorkflowSignalReceiptStore`, and `JpaWorkflowTimerScheduler` beans. | JPA repositories, `JpaContext` |

### Participant Worker Infrastructure (`participant/`)

| Component / Class | Responsibility | Dependencies |
| :--- | :--- | :--- |
| `WorkflowStepDispatchListener` | Spring `@EventListener` routing incoming `WorkflowTaskDispatchEvent`s to the first owning `WorkflowStepDispatchExecutor`. | `List<WorkflowStepDispatchExecutor>` |
| `WorkflowStepDispatchExecutor` | Executes forward (`WorkflowStepHandler`) and compensation (`CompensableStepHandler`) steps in `REQUIRES_NEW` transactions with `WorkflowStepReceiptRepository` deduplication and failure classification. | `WorkflowStepHandler`, `CompensableStepHandler`, `WorkflowStepReceiptRepository`, `DomainEventProducer`, `JacksonWorkflowPayloadCodec`, `PlatformTransactionManager`, `Clock` |
| `JpaWorkflowStepReceiptStore` & `JpaWorkflowStepReceiptEntity` | Generic JPA adapter implementing `WorkflowStepReceiptRepository` and `WorkflowStepReceiptCleaner` over module-owned `@MappedSuperclass` receipt entities. | `EntityManager`, `WorkflowStepReceipt` |
| `WorkflowStepReceiptRetention` | Purges expired participant step receipts in bounded `REQUIRES_NEW` transactions via `WorkflowStepReceiptCleaner`. | `WorkflowStepReceiptCleaner`, `PlatformTransactionManager`, `Clock` |

## 4. Key Data Flows

### 1. Execution Persistence, Outbox Dispatch & Timer Scheduling
1. Runtime calls `JpaWorkflowExecutionStore.create(...)` or `save(...)` inside the host transaction; `save(...)` checks `entity.getVersion()` (throwing `WorkflowConcurrencyException` on mismatch), bumps `transitionRevision`, serializes state fields via `JacksonWorkflowPayloadCodec`, and upserts `WorkflowNodeExecutionEntity` rows.
2. `OutboxWorkflowDispatchPublisher.publish(executionId, dispatches)` serializes each `dispatch.input()`, wraps it into `WorkflowTaskDispatchEvent`, and calls `DomainEventProducer.produce("workflow", executionId, events)` so outbox rows commit atomically with execution state.
3. `JpaWorkflowTimerScheduler.schedule(executionId, timers)` checks `existsByExecutionIdAndNodeIdAndNodeGenerationAndPurposeAndPhase(...)` and inserts new `SCHEDULED` `WorkflowTimerEntity` rows.
4. When reloading, `JpaWorkflowExecutionStore.find(executionId, definition)` acquires a `PESSIMISTIC_WRITE` lock via `findForTransition(...)` and calls `WorkflowSnapshotCodec.restore(...)` to deserialize payloads and verify `WorkflowExecutionState` consistency.

### 2. Participant Step Execution & Idempotency
1. `WorkflowStepDispatchListener.onTaskDispatch(event)` forwards `WorkflowTaskDispatchEvent` to the `WorkflowStepDispatchExecutor` whose registered forward/compensation maps own `(operation, phase)`.
2. `WorkflowStepDispatchExecutor.handle(event)` unwraps `WorkflowTaskDispatchMessage` and opens a `PROPAGATION_REQUIRES_NEW` transaction.
3. Inside the transaction, `receiptRepository.findByLogicalOperationId(...)` replays any existing `WorkflowStepReceipt` directly as a `WorkflowTaskOutcomeEvent` without re-invoking the handler.
4. On a miss, `invokeHandler(...)` deserializes `payloadJson` and runs `WorkflowStepHandler.invoke(...)` (`FORWARD`) or `CompensableStepHandler.compensate(...)` (`COMPENSATION`, returning `WorkflowUnit.INSTANCE`), persists a `SUCCEEDED` `WorkflowStepReceipt` via `saveIfAbsent(...)` (replaying on `ConcurrentReceiptRaceException`), and publishes `WorkflowTaskOutcomeEvent`.
5. `DomainException` with non-`INTERNAL` categories, `WorkflowPayloadCodecException`, handler contract violations, `IllegalArgumentException`, and `SecurityException` are persisted as `NON_RETRYABLE` `FAILED` receipts (with `REQUIRES_NEW` replay on concurrent receipt race); `DomainException` with `ErrorCategory.INTERNAL` and any other `RuntimeException` emit a `RETRYABLE` `WorkflowTaskOutcomeEvent` without writing a receipt so retries can re-execute.

### 3. Timer Lease Claiming & Execution Retention
1. A worker calls `JpaWorkflowTimerScheduler.claimDue(now, limit, lease)`, locking `SCHEDULED` (`dueAt <= now`) and expired `CLAIMED` (`leaseExpiresAt <= now`) rows via `PESSIMISTIC_WRITE`, assigning a `UUID` `claimToken`, and returning `WorkflowTimerClaim` records.
2. Before processing, the worker validates ownership via `isCurrent(claim, now)` (`findByIdForUpdate`), and after transition persistence calls `markFired(claim)`.
3. Periodically, `WorkflowRetentionCleaner.purgeExpired()` deletes `COMPLETED` and `COMPENSATED` runs older than `retention` in strict FK order: `workflow_timer` -> `workflow_signal_receipt` -> `workflow_start_receipt` -> `workflow_node_execution` -> `workflow_execution`.

## 5. Architectural Patterns, Decisions & Gotchas

- **Hybrid Relational + JSON Storage**: Queryable metadata (`status`, `caller_scope`, `node_generation`, `attempts`, `deadline_at`, `retry_at`) lives in indexed relational columns, while typed inputs/outputs/results live in `TEXT` JSON columns verified on restore by `WorkflowSnapshotCodec`.
- **Event Bridge Pattern**: `WorkflowTaskDispatchEvent` and `WorkflowTaskOutcomeEvent` decouple `workflow-participant` (pure JDK 21) from `com.grab.framework.domain.Event` without leaking framework types into `workflow-domain`.
- **Gotcha — `WorkflowSnapshotCodec` Re-validates Every Field on Restore**: `restore(...)` re-serializes decoded objects and compares `JsonNode` trees against stored JSON (`verifyValue(...)`, normalizing numeric scale and treating missing vs `null` optional fields as equivalent), and recalculates compensation inputs via `CompensationDefinition.buildInput(...)`. Breaking payload field renames/removals without bumping `payloadVersion` or migrating JSON will fail `find(...)` with `IllegalStateException`.
- **Gotcha — Pessimistic + Optimistic Dual Locking**: `JpaWorkflowExecutionStore.find(...)` takes a `PESSIMISTIC_WRITE` row lock (`for no key update`), AND `save(...)` also checks Hibernate `@Version`; always perform `find` -> transition -> `save` inside a single active JPA transaction.
- **Gotcha — `JpaWorkflowExecutionStore.toStored(...)` Requires a Start Receipt**: `find(...)` looks up `startReceiptRepository.findByExecutionId(...)` and throws `IllegalStateException` if missing; tests and callers inserting `WorkflowExecutionEntity` directly must also insert its `WorkflowStartReceipt`.
- **Gotcha — `WorkflowStepReceipt` No Longer Checks Payload Equality**: `WorkflowStepDispatchExecutor` dedupes strictly by `logicalOperationId` (matching S2 removal), assuming the orchestrator keeps inputs immutable per `logicalOperationId`.
- **Gotcha — Unwired Beans in `WorkflowInfraConfig`**: `OutboxWorkflowDispatchPublisher`, `WorkflowRetentionCleaner`, and `WorkflowStepDispatchExecutor` are instantiated by the consuming service (`workflow-service` or participant modules) because they depend on module-specific `DomainEventProducer`, `PlatformTransactionManager`, or `WorkflowStepHandler` beans.
