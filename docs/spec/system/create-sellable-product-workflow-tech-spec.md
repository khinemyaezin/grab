# Tech Spec: Create Sellable Product Workflow

- **Summary:** End-to-end orchestration, compensation, participant wiring, and public BFF setup for the `create-sellable-product` v1 workflow across `workflow-service`, `merchandising-service`, `channel-service`, and `seller-bff`.
- **Type:** Architecture Pattern
- **Feature Spec:** [Sellable Product Workflows on the Application Runtime](../features/feat_015-sellable-product-workflows-on-app-runtime.md)
- **Related Specs:** [Create Sellable Product Workflow](../workflows/create-sellable-product-workflow.md) | [Workflow Headless Runtime & Protocol](workflow-headless-runtime-and-protocol-tech-spec.md) | [Workflow Definition DSL](workflow-domain-definition-dsl-tech-spec.md)

---

## 1. Problem & Decision

### What breaks without this?

Creating a sellable product spans four isolated schemas across two domain services: product/variants/media/descriptions/status/publication in `catalog`, variant price sets in `pricing`, stock items and stock-path checks in `inventory`, and channel validation in `saleschannel`. Executing these mutations synchronously from a BFF leaves partial orphan records on mid-flow failure, suffers optimistic-lock contention when mutating `ProductEntity` concurrently, and couples public REST ingress to domain rollback logic.

### Decision

| Option | Decision | Why |
|:-------|:---------|:----|
| **6-Wave Saga in `workflow-service` + Schema-Local Participant Executors** | **Adopted** | Maximizes cross-schema parallelism, eliminates `ProductEntity` lock contention, enforces deterministic reverse-wave compensation with zero `IRREVERSIBLE` steps, and keeps every service decoupled via `workflow-event-contract` and `workflow-http-contract`. |
| **Synchronous BFF Orchestration over Internal HTTP** | **Rejected** | Loses durable crash recovery, retry/timer leases, and deterministic reverse-dependency compensation when downstream calls fail mid-flight. |
| **Single Sequential Pipeline (No Parallel Waves)** | **Rejected** | Unnecessarily serializes independent writes across `catalog`, `pricing`, and `inventory` and serializes read-only publication assertions across services. |
| **Direct Cross-Module Bean Calls in Monolith (`app`)** | **Rejected** | Breaks database-per-service isolation, prevents independent scaling, and violates headless service architecture boundaries. |

### Trade-offs

| Benefits | Trade-offs |
|:-----------|:-------------|
| **Deterministic Rollback:** Every mutating step is either `COMPENSATED` or `SUBSUMED_BY_PARENT`, allowing automatic `ReverseDependencyWavePlanner` rollback to `COMPENSATED`. | **Eventual Completion & Polling:** Clients receive `202 Accepted` from Seller BFF and poll `GET /api/v1/workflows/create-sellable-product/{workflowId}` until a terminal state is reached. |
| **Strict Service Decoupling:** `workflow-service` depends only on pure contract records and step descriptors, never on domain application modules. | **Explicit Participant Setup:** Each participating bounded context requires its own `workflow_step_receipt` migration, receipt store, dispatch executor, and Redpanda contract wiring. |

---

## 2. How It Works

### Core Concept

The `create-sellable-product` workflow (`name = "create-sellable-product"`, `definitionVersion = 1`, `payloadVersion = 1`) models sellable product creation as a deterministic 6-wave DAG built with the pure Java 21 `workflow-domain` DSL. The product root is always created in `DRAFT` first so independent resource provisioning (`catalog` metadata, `pricing`, `inventory`) can execute in parallel before activating the product status, running parallel publication assertions, and publishing to sales channels.

```mermaid
flowchart TD
    Pre["Pre-Flight Scope & Input Validation"] --> W1["Wave 1: Catalog Root Creation (DRAFT)"]
    W1 --> W2["Wave 2: Parallel Provisioning (Metadata, Pricing, Inventory)"]
    W2 --> W3["Wave 3: Catalog Status Activation"]
    W3 --> W4["Wave 4: Parallel Publication Assertions (Read-Only)"]
    W4 --> W5["Wave 5: Catalog Channel Publication"]
    W5 --> W6["Wave 6: Local Result Projection"]
```

### Execution Waves & Step Matrix

Wave 2 runs three parallel branches: a sequential `catalog-metadata` group (`replace-media` then `replace-descriptions`, preventing concurrent optimistic-lock conflicts on the product aggregate), `create-pricing`, and `create-inventory`. Wave 4 runs three read-only assertions in parallel only when `product.status` is `ACTIVE` and `publicationLines` is non-empty, followed by Wave 5 publication and Wave 6 in-engine result projection.

| Wave | Step ID | Operation | Owner Service (Module) | Mode | Compensation / Parent | Execution Condition |
|:----:|:--------|:----------|:-----------------------|:-----|:----------------------|:--------------------|
| 1 | `create-product-set` | `catalog.create-product-set` | `merchandising-service` (`catalog`) | `COMPENSATED` | `catalog.delete-product` | Always (forces initial `DRAFT` status) |
| 2A-1 | `replace-media` | `catalog.replace-media` | `merchandising-service` (`catalog`) | `SUBSUMED_BY_PARENT` | Undone by `create-product-set` | `medias != null && !medias.isEmpty()` |
| 2A-2 | `replace-descriptions` | `catalog.replace-descriptions` | `merchandising-service` (`catalog`) | `SUBSUMED_BY_PARENT` | Undone by `create-product-set` | `descriptions != null && !descriptions.isEmpty()` |
| 2B | `create-pricing` | `pricing.create-variant-price-sets` | `merchandising-service` (`pricing`) | `COMPENSATED` | `pricing.delete-price-sets` | `pricingLines != null && !pricingLines.isEmpty()` |
| 2C | `create-inventory` | `inventory.create-items` | `merchandising-service` (`inventory`) | `COMPENSATED` | `inventory.discontinue-items` | `inventoryLines != null && !inventoryLines.isEmpty()` |
| 3 | `apply-status` | `catalog.apply-status` | `merchandising-service` (`catalog`) | `SUBSUMED_BY_PARENT` | Undone by `create-product-set` | `status` non-blank and not `DRAFT` |
| 4A | `assert-sales-channels` | `saleschannel.assert-publication-targets` | `channel-service` (`saleschannel`) | `READ_ONLY` | None | `status == ACTIVE` and `publicationLines` non-empty |
| 4B | `assert-product-publishable` | `catalog.assert-product-publishable` | `merchandising-service` (`catalog`) | `READ_ONLY` | None | `status == ACTIVE` and `publicationLines` non-empty |
| 4C | `assert-stock-paths` | `inventory.assert-stock-paths` | `merchandising-service` (`inventory`) | `READ_ONLY` | None | `status == ACTIVE` and `publicationLines` non-empty |
| 5 | `publish-targets` | `catalog.publish-targets` | `merchandising-service` (`catalog`) | `COMPENSATED` | `catalog.unpublish-targets` | `status == ACTIVE` and `publicationLines` non-empty |
| 6 | *(Local Map)* | *(In-Engine Projection)* | `workflow-service` | Pure `MapNode` | None | Always after selected branches complete |

### Reverse Compensation Waves

Zero steps are `IRREVERSIBLE`. When any step fails with a `NON_RETRYABLE` error or exhausts retries, `ReverseDependencyWavePlanner` computes reverse waves from the snapshotted forward dependency graph and executes only compensations for steps that succeeded.

```mermaid
flowchart TD
    Fail["Failure Trigger (Non-Retryable or Retry Exhausted)"] --> RW1["Reverse Wave 1: Unpublish Channel Targets"]
    RW1 --> RW2A["Reverse Wave 2A: Delete Variant Price Sets"]
    RW1 --> RW2B["Reverse Wave 2B: Discontinue Inventory Items"]
    RW2A --> RW3["Reverse Wave 3: Delete Product Root (Subsumes Media, Descriptions, Status)"]
    RW2B --> RW3
    RW3 --> Done["Terminal Status: COMPENSATED"]
```

### Pre-Flight Validation & Contract Mapping

Before any workflow execution row is created, synchronous pre-flight validation checks caller authorization and structural invariants.

| Check Category | Enforced Rule | Failure Behavior |
|:---------------|:--------------|:-----------------|
| **Scope Match** | `callerScope` must equal `input.merchantId`, and both `merchantId` and `actorId` must be non-blank. | Rejects with `WorkflowAuthorizationException` (403 via BFF). |
| **Product Fields** | `product.name`, `categoryId`, `condition`, `slug` must be non-blank; `variants` must be non-empty. | Rejects synchronously with `IllegalArgumentException` (400). |
| **Batch Bounds** | Every collection (`variants`, `variations`, `variantTypes`, `options`, `pricingLines`, `rules`, `inventoryLines`, `publicationLines`, `medias`, `descriptions`) must have size `<= 100`. | Rejects synchronously before persistence. |
| **SKU Integrity** | Variant SKUs must be non-blank and unique; every pricing, inventory, and publication line SKU must reference a declared variant SKU. | Rejects synchronously; runtime resolves `sku -> variantId` via `VariantSkuResolver`. |
| **Pair Uniqueness** | `(sku, locationId)` in `inventoryLines` and `(sku, salesChannelId)` in `publicationLines` must be unique. | Rejects duplicate target lines upfront. |
| **Inventory & Pricing Policy** | `inventoryLines` cannot target a variant with `manageInventory == false`; pricing `amount >= 0`, `minQuantity >= 1`, `maxQuantity >= 1`, `minQuantity <= maxQuantity`; stock numbers `>= 0`. | Rejects invalid lines upfront. |
| **Publication Precondition** | Waves 4 and 5 run only when `product.status` equals `ACTIVE` (case-insensitive) and `publicationLines` is non-empty; non-`ACTIVE` statuses skip Waves 4–5 cleanly. | Skips publication waves without error. |

### Execution Lifecycle

```mermaid
stateDiagram-v2
    [*] --> Accepted : Start validated & persisted
    Accepted --> Running : Wave 1 dispatched to outbox
    Running --> Completed : Wave 6 result projected
    Running --> Compensating : Non-retryable failure or retry exhaustion
    Compensating --> Compensated : All reverse waves succeeded
    Compensating --> NeedsAttention : Compensation failure or deadline breach
    Completed --> [*]
    Compensated --> [*]
    NeedsAttention --> [*]
```

---

## 3. How This Workflow Is Set Up

Setting up `create-sellable-product` spans four deployable services and two shared contract modules. Each layer has a dedicated setup responsibility so no service shares persistence schemas or internal domain classes.

```mermaid
flowchart LR
    BFF["Seller BFF\n(Public REST & OIDC)"] -->|"Internal HTTP\n(/internal/v1/workflows)"| WF["Workflow Coordinator\n(workflow-service)"]
    WF -->|"Outbox -> Event Broker\n(workflow.task.dispatched)"| Broker["Event Broker\n(Redpanda)"]
    Broker -->|"Dispatch Event"| Merch["Merchandising Participants\n(Catalog, Pricing, Inventory)"]
    Broker -->|"Dispatch Event"| Chan["Channel Participant\n(Sales Channel)"]
    Merch -->|"Outbox -> Event Broker\n(workflow.task.outcome)"| Broker
    Chan -->|"Outbox -> Event Broker\n(workflow.task.outcome)"| Broker
    Broker -->|"Outcome Event"| WF
```

### Step 1: Maven Module Dependencies

Wire the shared contract and infrastructure libraries so contracts remain API-only and `workflow-service` stays free of domain module dependencies.

| Module | Required Dependencies to Add | Purpose |
|:-------|:-----------------------------|:--------|
| `service/workflow/workflow-event-contract` | `io.workflow.domain:workflow-core` | Shares compile-time `WorkflowStepDescriptor` constants and immutable payload records across orchestrator and participants with zero third-party deps. |
| `service/workflow/workflow-service` | `workflow-event-contract`, `workflow-http-contract`, `workflow-infrastructure` | Registers the workflow definition, exposes `/internal/v1/workflows/...`, and persists runtime state. |
| `service/marchendising/merchandising-service` | `workflow-event-contract`, `workflow-infrastructure` | Consumes task dispatches and executes `catalog`, `pricing`, and `inventory` step handlers with schema-local receipts. |
| `service/channel/channel-service` | `workflow-event-contract`, `workflow-infrastructure` | Consumes task dispatches and executes `saleschannel` assertion handler with schema-local receipts. |
| `service/seller-bff` | `workflow-http-contract`, `workflow-event-contract` | Invokes `workflow-service` internal HTTP APIs and serializes/deserializes `CreateSellableProductInput` and `CreateSellableProductResult`. |

### Step 2: Shared Contracts & Runtime Query Metadata

1. **Workflow Payload & Step Descriptor Registry** (`service/workflow/workflow-event-contract/.../sellableproduct/`):
   - Define `CreateSellableProductInput`, `CreateSellableProductResult`, and all 17 immutable step request/result/undo records using primitives, `String`, `BigDecimal`, and nested records only.
   - Register all 10 canonical `WorkflowStepDescriptor<Q, R, C>` constants in `SellableProductStepDescriptors` (4 `compensable`, 3 `subsumed`, 3 `assertion`) along with pure undo payload mappers (`toDeleteProductUndo`, `toDeletePriceSetsUndo`, `toDiscontinueInventoryUndo`, `toUnpublishTargetsUndo`).
2. **Runtime Execution Query Metadata** (`workflow-core`, `workflow-infrastructure`, `workflow-http-contract`, `workflow-service`):
   - Expose `resultJson`, `errorMessage`, and `failureReason` through `WorkflowExecutionMetadata`, populated in `JpaWorkflowExecutionStore.findMetadata(...)` from `workflow_execution`.
   - Propagate those three fields through `WorkflowExecutionSummary`, `GetWorkflowRuntimeExecutionQueryHandler`, and `WorkflowRuntimeHttpResponse` so Seller BFF can render terminal product/price/inventory outputs and failure messages.

### Step 3: Workflow Definition Auto-Registration in `workflow-service`

1. **Provider Bean**: Implement `WorkflowDefinitionProvider<CreateSellableProductInput, CreateSellableProductResult>` as a Spring `@Component` (`CreateSellableProductWorkflowProvider`) under `com.grab.service.workflow.internal.definition.sellableproduct`.
2. **Auto-Discovery**: `WorkflowConfiguration.workflowDefinitionRegistry(ObjectProvider<WorkflowDefinitionProvider<?, ?>>)` automatically discovers and registers every `WorkflowDefinitionProvider` bean at startup, running `WorkflowDefinitionValidator` before accepting traffic.
3. **Pure Helpers**: Extract `CreateSellableProductValidator` for synchronous `validateStart(callerScope, input)` checks and `VariantSkuResolver` for mapping `CreateProductSetStepResult` variant SKUs to `variantId`s inside `.input(ctx -> ...)` lambdas.
4. **Database & Runtime Wiring**: `workflow-service` runs Flyway migration `db/migration/workflows/V1__workflow_schema.sql` against its dedicated `workflows` schema (`workflowsDataSource` / `workflowsTransactionManager`), registers `workflow.task.dispatched` and `workflow.task.outcome` v1 in `WorkflowRedpandaEventContractsConfig`, and consumes outcomes via `WorkflowTaskOutcomeEventListener`.

### Step 4: Domain Participant Setup (`merchandising-service` & `channel-service`)

Every participating bounded context follows an identical 5-part setup recipe so receipt storage, business mutation, and outcome outbox publication commit in one schema-local transaction.

#### 4A. Per-Context Database Migration & JPA Receipt Store

Add a Flyway migration creating `workflow_step_receipt` (primary key `logical_operation_id`, indexed on `recorded_at`) in each participating schema, paired with a JPA entity extending `JpaWorkflowStepReceiptEntity`.

| Service | Bounded Context | Flyway Migration | Receipt Entity | Receipt Store Bean |
|:--------|:----------------|:-----------------|:---------------|:-------------------|
| `merchandising-service` | `catalog` | `db/migration/catalog/V7__workflow_step_receipt.sql` | `CatalogWorkflowStepReceiptEntity` | `catalogWorkflowStepReceiptStore` |
| `merchandising-service` | `pricing` | `db/migration/pricing/V4__workflow_step_receipt.sql` | `PricingWorkflowStepReceiptEntity` | `pricingWorkflowStepReceiptStore` |
| `merchandising-service` | `inventory` | `db/migration/inventory/V5__workflow_step_receipt.sql` | `InventoryWorkflowStepReceiptEntity` | `inventoryWorkflowStepReceiptStore` |
| `channel-service` | `saleschannel` | `db/migration/saleschannel/V5__workflow_step_receipt.sql` | `SalesChannelWorkflowStepReceiptEntity` | `salesChannelWorkflowStepReceiptStore` |

Each `*WorkflowStepReceiptStore` bean resolves its schema-bound `EntityManager` via `JpaContext.getEntityManagerByManagedType(<Context>WorkflowStepReceiptEntity.class)` and instantiates `JpaWorkflowStepReceiptStore`.

#### 4B. Per-Context `WorkflowStepDispatchExecutor` & Service Listener

1. **Service-Level Shared Wiring** (`MerchandisingWorkflowParticipantConfig` & `ChannelWorkflowParticipantConfig`):
   - Declare a service-scoped `JacksonWorkflowPayloadCodec` bean and UTC `Clock` bean.
   - Declare one `WorkflowStepDispatchListener` bean injected with `List<WorkflowStepDispatchExecutor>`. Its `@EventListener` routes each incoming `WorkflowTaskDispatchEvent` to the first executor whose registered handler owns `(operation, phase)`.
2. **Per-Context Executor Wiring**: Bind one `WorkflowStepDispatchExecutor` per bounded context with its own `PlatformTransactionManager` (`PROPAGATION_REQUIRES_NEW`) and `DomainEventProducer`:

| Config Class | Module Name | Transaction Manager | Outbox Producer | Registered Handlers |
|:-------------|:------------|:--------------------|:----------------|:--------------------|
| `CatalogWorkflowParticipantConfig` | `catalog` | `catalogTransactionManager` | `catalogDomainEventProducer` | `CreateProductSetStepHandler`, `ReplaceProductMediaStepHandler`, `ReplaceProductDescriptionsStepHandler`, `ApplyProductStatusStepHandler`, `AssertProductPublishableStepHandler`, `PublishTargetsStepHandler` |
| `PricingWorkflowParticipantConfig` | `pricing` | `pricingTransactionManager` | `pricingDomainEventProducer` | `CreateVariantPriceSetsStepHandler` |
| `InventoryWorkflowParticipantConfig` | `inventory` | `inventoryTransactionManager` | `inventoryDomainEventProducer` | `CreateInventoryItemsStepHandler`, `AssertStockPathsStepHandler` |
| `SalesChannelWorkflowParticipantConfig` | `saleschannel` | `salesChannelTransactionManager` | `salesChannelDomainEventProducer` | `AssertPublicationTargetsStepHandler` |

#### 4C. Step Handler CQRS Delegation

Step handlers never touch JPA repositories directly; every handler verifies `Objects.equals(call.callerScope(), merchantId)` and dispatches strictly through its service's scoped bus.

| Step Handler | Interface | Scoped Bus | Forward Command / Query | Compensation Command |
|:-------------|:----------|:-----------|:------------------------|:---------------------|
| `CreateProductSetStepHandler` | `CompensableStepHandler` | `merchandisingCommandBus` | `CreateProductSetCommand` | `DeleteProductCommand` |
| `ReplaceProductMediaStepHandler` | `WorkflowStepHandler` | `merchandisingCommandBus` | `ReplaceProductMediaCommand` | *(Subsumed)* |
| `ReplaceProductDescriptionsStepHandler` | `WorkflowStepHandler` | `merchandisingCommandBus` | `ReplaceProductDescriptionsCommand` | *(Subsumed)* |
| `ApplyProductStatusStepHandler` | `WorkflowStepHandler` | `merchandisingCommandBus` | `ApplyProductStatusCommand` | *(Subsumed)* |
| `AssertProductPublishableStepHandler` | `WorkflowStepHandler` | `merchandisingQueryBus` | `CheckProductPublishableQuery` | *(Read-only)* |
| `PublishTargetsStepHandler` | `CompensableStepHandler` | `merchandisingCommandBus` | `PublishProductToChannelCommand` | `UnpublishProductFromChannelCommand` |
| `CreateVariantPriceSetsStepHandler` | `CompensableStepHandler` | `merchandisingCommandBus` | `CreateVariantPriceAssignmentCommand` | `DeletePriceSetCommand` |
| `CreateInventoryItemsStepHandler` | `CompensableStepHandler` | `merchandisingCommandBus` | `CreateInventoryCommand` (scope `merchant.account`) | `DiscontinueInventoryCommand` |
| `AssertStockPathsStepHandler` | `WorkflowStepHandler` | `merchandisingQueryBus` | `CheckChannelStockPathQuery` | *(Read-only)* |
| `AssertPublicationTargetsStepHandler` | `WorkflowStepHandler` | `channelQueryBus` | `CheckSalesChannelUsableQuery` | *(Read-only)* |

#### 4D. Redpanda Event Contract Registration

Register both v1 contracts (`key = executionId`) in `WorkflowRedpandaEventContractsConfig`, `MerchandisingRedpandaEventContractsConfig`, and `ChannelRedpandaEventContractsConfig`:

- `workflow.task.dispatched` (schema version `1`) -> `WorkflowTaskDispatchEvent`
- `workflow.task.outcome` (schema version `1`) -> `WorkflowTaskOutcomeEvent`

### Step 5: Seller BFF Public Ingress Setup (`service/seller-bff`)

1. **HTTP Client Wiring**: Configure `grab.http.clients.workflow.base-url` (default `http://localhost:8085`) in `application.yml`, expose the `workflowWebClient` bean in `SellerHttpClientsConfig`, and implement `SellerWorkflowOutboundPort` via `WorkflowHttpClientAdapter` (`WebClientExecutor` calling `POST /internal/v1/workflows/start`, `GET /internal/v1/workflows/executions/{id}?callerScope=...`, and `GET /internal/v1/workflows/executions/{id}/nodes?callerScope=...`).
2. **Perimeter Security**: Register `SellerWorkflowSecurityConfigurer` requiring `CatalogAuthorityManifest.WRITE` on `POST /api/v1/workflows/create-sellable-product` and `CatalogAuthorityManifest.READ` on `GET`/`HEAD /api/v1/workflows/create-sellable-product/{workflowId}`.
3. **CQRS & Controller Separation**:
   - `SellerWorkflowController` extracts `merchantId = principal.requiredScopeId()` and `actorId = principal.requiredPlatformUserId()` from `SellerSecurityPrincipal`, delegating writes to `SellerWorkflowCommandService` (`sellerCommandBus` -> `StartCreateSellableProductWorkflowCommandHandler`) and reads to `SellerWorkflowQueryService` (`sellerQueryBus` -> `GetCreateSellableProductWorkflowQueryHandler`).
   - Single-operation MapStruct mappers (`StartCreateSellableProductWorkflowMapper`, `GetCreateSellableProductWorkflowMapper`) convert public request/response DTOs.
   - `CreateSellableProductModelAssembler` attaches HATEOAS links (`get-create-sellable-product` on `POST` `202 Accepted` with `Location` header, `self` on `GET`, and `get-product` via `SellerProductApiLinks` once `productId` is resolved).

### Step 6: Runtime Configuration Checklist

To run `create-sellable-product` end-to-end across all four services, configure these properties per environment:

| Service | Required Properties / Environment Variables | Purpose |
|:--------|:--------------------------------------------|:--------|
| `workflow-service` | `SERVER_PORT=8085`, `WORKFLOW_DB_URL`, `WORKFLOW_STARTS_ENABLED=true`, `WORKFLOW_WORKERS_ENABLED=true`, `REDPANDA_ENABLED=true`, `REDPANDA_CONSUMER_ENABLED=true`, `REDPANDA_TOPIC`, `REDPANDA_CONSUMER_SUBSCRIBED_EVENTS=workflow.task.outcome` | Starts executions, runs timer worker, publishes `workflow.task.dispatched`, and consumes `workflow.task.outcome`. |
| `merchandising-service` | `MERCHANDISING_DB_URL`, `REDPANDA_ENABLED=true`, `REDPANDA_CONSUMER_ENABLED=true`, `REDPANDA_TOPIC`, `REDPANDA_CONSUMER_SUBSCRIBED_EVENTS` including `workflow.task.dispatched` | Runs Flyway V7/V4/V5 receipt tables, consumes dispatches for `catalog`/`pricing`/`inventory`, and publishes `workflow.task.outcome`. |
| `channel-service` | `CHANNEL_DB_URL`, `REDPANDA_ENABLED=true`, `REDPANDA_CONSUMER_ENABLED=true`, `REDPANDA_TOPIC`, `REDPANDA_CONSUMER_SUBSCRIBED_EVENTS` including `workflow.task.dispatched` | Runs Flyway V5 receipt table, consumes dispatches for `saleschannel`, and publishes `workflow.task.outcome`. |
| `seller-bff` | `GRAB_HTTP_CLIENTS_WORKFLOW_URL=http://<workflow-host>:8085`, Seller OIDC & Redis session settings | Authenticates seller principal and proxies start/poll calls to `workflow-service`. |

### Component Responsibilities

| Component | Role | What It Does |
|:----------|:-----|:-------------|
| **Seller BFF** | Authenticated Ingress | Validates HTTP DTOs, extracts verified `merchantId` and `actorId` from session principal, starts workflows, and projects status + HATEOAS links. |
| **Workflow Coordinator** | Saga State Machine | Validates start invariants, persists execution/node/start-receipt state, orchestrates 6 forward waves and 3 reverse compensation waves, and manages timer leases. |
| **Participant Dispatch Executor** | Atomic Step Runner | Deduplicates by `logicalOperationId`, runs forward or compensation handlers inside the owning context transaction, saves step receipts, and classifies errors. |
| **Domain Step Handlers** | Thin Inbound Adapters | Verify `callerScope == merchantId` and delegate exclusively to the owning service's scoped `CommandBus` or `QueryBus`. |
| **Event Broker** | Async Transport | Carries `workflow.task.dispatched` and `workflow.task.outcome` v1 envelopes partitioned by `executionId`. |

### Runtime Flow

```mermaid
sequenceDiagram
    participant Client as Seller Web Client
    participant BFF as Seller BFF
    participant WF as Workflow Coordinator
    participant Broker as Event Broker
    participant Part as Domain Participant

    Client->>BFF: POST /api/v1/workflows/create-sellable-product
    BFF->>WF: POST /internal/v1/workflows/start (callerScope = merchantId)
    WF->>WF: Validate input, persist execution & Wave 1 outbox
    WF-->>BFF: 200 OK (executionId, RUNNING)
    BFF-->>Client: 202 Accepted (Location + get-create-sellable-product link)

    WF->>Broker: Publish workflow.task.dispatched (executionId)
    Broker->>Part: Deliver dispatch event
    Part->>Part: Tx: Check receipt -> Dispatch CQRS -> Save receipt -> Write outcome outbox
    Part->>Broker: Publish workflow.task.outcome (SUCCEEDED / FAILED)
    Broker->>WF: Deliver outcome event
    WF->>WF: Advance wave or plan reverse compensation waves

    Client->>BFF: GET /api/v1/workflows/create-sellable-product/{workflowId}
    BFF->>WF: GET /executions/{id} & /nodes (callerScope = merchantId)
    WF-->>BFF: Execution status, nodes, resultJson / errorMessage
    BFF-->>Client: 200 OK (status, currentStep, productId, pricePairs, inventoryItemIds)
```

---

## 4. Implementation Rules

> These are **non-negotiable contracts**. An implementation is compliant only when **all** rules are satisfied.

| Rule | Requirement |
|:-----|:------------|
| **R-01** | `CreateSellableProductWorkflowProvider` **MUST** remain decoupled from domain application modules (`catalog`, `pricing`, `inventory`, `saleschannel`) and depend solely on `workflow-core` and `workflow-event-contract`. |
| **R-02** | Every mutating step in `create-sellable-product` **MUST** declare either `COMPENSATED` or `SUBSUMED_BY_PARENT` compensation metadata; `IRREVERSIBLE` steps **MUST NOT** be introduced. |
| **R-03** | Wave 1 (`create-product-set`) **MUST** force product creation in `DRAFT` status regardless of requested target status, deferring activation to Wave 3 (`apply-status`) after Wave 2 completes. |
| **R-04** | `replace-media` and `replace-descriptions` **MUST** execute sequentially inside the `catalog-metadata` group so concurrent updates never contend on the same product aggregate version. |
| **R-05** | Seller BFF **MUST** derive `merchantId` (`callerScope`) and `actorId` exclusively from the authenticated `SellerSecurityPrincipal`, and every start validator and participant handler **MUST** enforce `callerScope.equals(merchantId)`. |
| **R-06** | Each participant bounded context (`catalog`, `pricing`, `inventory`, `saleschannel`) **MUST** execute step logic, `workflow_step_receipt` persistence, and `WorkflowTaskOutcomeEvent` outbox insertion in a single schema-local `REQUIRES_NEW` transaction. |
| **R-07** | Duplicate deliveries carrying an existing `logicalOperationId` **MUST** replay the persisted receipt outcome without re-invoking domain commands, including after concurrent receipt insert races. |
| **R-08** | Participant `DomainException`, `IllegalArgumentException`, and `SecurityException` failures **MUST** roll back business writes, record a `NON_RETRYABLE` failure receipt in a fresh transaction, and emit a failed outcome; unexpected `RuntimeException` failures **MUST** emit a `RETRYABLE` outcome without saving a permanent receipt. |
| **R-09** | Participant step handlers **MUST** delegate strictly through their service's scoped `CommandBus` or `QueryBus` and **MUST NOT** access Spring Data JPA repositories or cross-schema tables directly. |
| **R-10** | `workflow-service`, `merchandising-service`, and `channel-service` **MUST** register v1 Redpanda contracts for both `workflow.task.dispatched` and `workflow.task.outcome` keyed by `executionId`. |
| **R-11** | Public REST endpoints, Jakarta Bean Validation DTOs, and HATEOAS link assembly **MUST** reside exclusively in `seller-bff`; `workflow-service` **MUST** expose only internal `/internal/v1/workflows/...` HTTP contract adapters. |
| **R-12** | Any breaking change to the workflow DAG structure or payload schema **MUST** increment `definitionVersion` (and `payloadVersion` when payloads change) rather than mutating v1 in place. |

---

## 5. Verification & Traceability

| Layer | Test Suite | Verified Behavior |
|:------|:-----------|:------------------|
| **Pure Workflow Domain** | [CreateSellableProductWorkflowHarnessTest.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/service/workflow/workflow-service/src/test/java/com/grab/service/workflow/internal/definition/sellableproduct/CreateSellableProductWorkflowHarnessTest.java) | Full 6-wave happy path, optional branch skipping, Wave 2 parallel compensation, Wave 4 assertion failure rollback, Wave 5 3-wave reverse compensation, and all `validateStart` rejection cases. |
| **Workflow Runtime & Schema** | [WorkflowRuntimeHttpAdapterTest.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/service/workflow/workflow-service/src/test/java/com/grab/service/workflow/internal/adapter/inbound/http/WorkflowRuntimeHttpAdapterTest.java), [WorkflowConfigurationTest.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/service/workflow/workflow-service/src/test/java/com/grab/service/workflow/internal/config/WorkflowConfigurationTest.java), [WorkflowSchemaValidationTest.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/service/workflow/workflow-service/src/test/java/com/grab/service/workflow/internal/config/WorkflowSchemaValidationTest.java) | Auto-registration of `create-sellable-product` v1, internal HTTP start/query contract serialization including `resultJson`/`errorMessage`, idempotent start replay, and PostgreSQL schema validation. |
| **Participant Executors & Handlers** | [WorkflowStepDispatchExecutorTest.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/workflow-infrastructure/src/test/java/com/grab/workflow/infrastructure/participant/WorkflowStepDispatchExecutorTest.java), [MerchandisingSellableProductStepHandlersTest.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/service/marchendising/merchandising-service/src/test/java/com/grab/service/merchandising/internal/workflow/MerchandisingSellableProductStepHandlersTest.java), [AssertPublicationTargetsStepHandlerTest.java](file:///Users/khinemyaezin/Repository/grab-ecommerce/grab/service/channel/channel-service/src/test/java/com/grab/service/channel/saleschannel/internal/adapter/inbound/workflow/AssertPublicationTargetsStepHandlerTest.java) | Atomic receipt + command + outbox commit, duplicate `logicalOperationId` replay, `DomainException` -> `NON_RETRYABLE` classification, scope enforcement, and compensation execution. |
| **Architecture Compliance** | `WorkflowArchitectureTest` & `ServiceArchitectureTest` | Pure `workflow-domain` isolation, zero native SQL, scoped CQRS bus isolation, zero cross-schema joins, and BFF-only HATEOAS boundaries. |
