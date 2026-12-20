# R12. Outbound Infrastructure & Platform Adapters

Load when working with platform kits, storage adapters, transactional outbox, job scheduling, Redpanda event transport, or workflow infrastructure.

## Scope & Components

Outbound platform adapters provide technical capabilities driven by the application:

| Module | Location | Responsibility |
|---|---|---|
| Storage Adapter | `storage-adapter-s3/` | Implements `FileStoragePort` using AWS S3 SDK (SeaweedFS S3 in local Compose). |
| Outbox Infrastructure | `outbox-infrastructure/` | Transactional outbox event publishing, persistence, claim/retry engine, and consumer inbox deduplication. |
| Outbox–Redpanda Bridge | `outbox-redpanda-adapter/` | Bridges `framework` outbox contracts (`OutboxEventDispatcher`, `OutboxDeliveryContext`) to `framework.messaging` broker ports (`RedpandaOutboxEventDispatcher`, `OutboxContextRedpandaMessageHandler`, `RedpandaEventContractRegistry`). |
| Scheduling Infrastructure | `scheduling-infrastructure/` | Cluster-singleton (ShedLock) and competing-worker scheduled job execution (`ModuleJobScheduler`, `OutboxScheduledJobs`, `InboxScheduledJobs`). |
| Manifest Adapter Persistence | `manifest-adapter-persistence/` | Reusable security manifest persistence state and publication/query adapters. |
| Workflow Infrastructure | `workflow-infrastructure/` | Saga orchestrations, step execution, compensating transactions, workflow outbox. |
| Redpanda Adapter | `redpanda-adapter/` | Kafka/Redpanda transport implementing `framework.messaging` ports (`MessageBrokerPublisher`, `MessageBrokerSubscriber`, `RedpandaConsumerListener`, DLT error handling) decoupled from outbox and domain types. |
| Logger Adapter | `logger-slf4j/` | Structured SLF4J logging and MDC `TraceContext` implementation. |

## Rules

### 1. Storage (`storage-adapter-s3`)
- Implements `FileStoragePort` declared in `framework`.
- Does not contain business logic. Handles S3 upload, download, presigned URLs, and bucket management.
- Wired into `service/marchendising/merchandising-service` via Spring `@Configuration` (backed by SeaweedFS in Compose).

### 2. Outbox (`outbox-infrastructure`) & Scheduling (`scheduling-infrastructure`)
- Outbox and inbox tables live in each bounded context's isolated database schema.
- Events are written inside the business transaction; `OutboxModule` builds the producer and relay per module.
- Scheduled polling/cleanup jobs are registered with `scheduling-infrastructure` (`ShedLockSingletonJobExecutor` for singleton cleanup/sweeper jobs) using each module's own `DataSource` and schema.

### 3. Redpanda Event Transport (`redpanda-adapter`) & Outbox Bridge (`outbox-redpanda-adapter`)
- `framework` (`com.grab.framework.messaging`) owns the API-only broker port contracts (`MessageBrokerPublisher`, `MessageBrokerSubscriber`, `BrokerMessageHandler`, `BrokerMessageFilter`, `BrokerOutboundMessage`, `BrokerInboundMessage`, `BrokerHeaders`, sealed `NonRetryableBrokerMessageException`).
- `redpanda-adapter` owns Kafka/Redpanda producer, consumer, `ConfiguredBrokerMessageFilter`, and dead-letter transport (`KafkaTemplateRedpandaPublisher`, `RedpandaMessageBrokerSubscriber`, `RedpandaConsumerListener`, `RedpandaConsumerErrorHandlerFactory`).
- `outbox-redpanda-adapter` implements `OutboxEventDispatcher` via `RedpandaOutboxEventDispatcher` and `BrokerMessageHandler` via `OutboxContextRedpandaMessageHandler`, depending on `framework.messaging` ports in production code (enforced by ArchUnit) while keeping `outbox-infrastructure` and `redpanda-adapter` independent of each other.
- Kafka client dependencies (`spring-kafka`) belong strictly in `redpanda-adapter`, `outbox-redpanda-adapter` (transitively), and service/BFF runtime assembly—NEVER imported in `*-domain`, `*-application`, `*-adapter-persistence`, `outbox-infrastructure`, `*-event-contract`, `outbox-redpanda-adapter` production code, or `seller-bff` source code.

### 4. Manifest Adapter Persistence (`manifest-adapter-persistence`)
- Implements the framework security manifest publication ports and reusable JPA publication state mapping.
- Depends on framework contracts and JPA APIs only; it does not depend on generic outbox infrastructure or bounded-context modules.
- The pure `PublicationEligibilityPolicy` is part of `framework` under `com.grab.framework.security.policy`.
- Owner persistence adapters provide the concrete state entity and owner service assembly provides the event factory and outbox producer.

### 5. Workflow (`workflow-infrastructure`)
- Three-layer platform kit: `framework.workflow` -> `workflow-infrastructure` -> `service/workflow/workflow-service`.
- No separate `workflow-domain` or `workflow-application`.
- Orchestrates multi-context flows without two-phase commit via `workflow-http-contract` and `workflow-event-contract`.

## MUST
- Implement ports defined in `framework` or application layer.
- Keep platform adapters decoupled from specific domain models.
- Use module-specific datasources, schemas, and transaction managers where persistence is needed.

## MUST NOT
- Bypass ports to invoke infrastructure directly from domain aggregates or policies.
- Introduce direct dependencies between domain/application modules and specific cloud providers or message brokers.
