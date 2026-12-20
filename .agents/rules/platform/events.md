# R17. Events & Transactional Outbox

Load when adding domain events, integration events, outbox relays, Redpanda dispatchers, or event listeners.

## Schema-Isolated Transactional Outbox & Broker Choreography

To eliminate distributed transactions across isolated schemas and standalone services, cross-domain state changes rely on the **Transactional Outbox Pattern** paired with `outbox-infrastructure`, `outbox-redpanda-adapter`, and `redpanda-adapter`:
1. When an aggregate changes state within a local module transaction, it records an internal domain event via `addEvent(...)` (`domain/events.md`). The persistence write adapter drains it via `pullEvents()`, translates cross-context facts into the matching `*-event-contract` integration event record, and inserts the outbox row inside that same module schema transaction.
2. A schema-isolated outbox relay (`OutboxDeliveryEngine` / `OutboxScheduledJobs` via `scheduling-infrastructure`) claims pending rows, binds `OutboxDeliveryContext`, and invokes `OutboxEventDispatcher` (in-process `ApplicationEventPublisher` and/or `RedpandaOutboxEventDispatcher` in `outbox-redpanda-adapter` publishing via `redpanda-adapter`), then marks the row published.
3. Consuming services/modules receive integration events, restore delivery/trace context, persist an inbox receipt (`ProcessedEventRepository` / `AbstractIntegrationEventListener`) inside their own module transaction, and cascade local commands via their scoped `CommandBus`.

## Event Dispatch & Listener Annotation Rules

The choice of listener annotation depends on the **event delivery mechanism and transaction lifecycle**, NOT the package folder:

| Event Source | Annotation | Rationale |
|---|---|---|
| **Outbox-dispatched events** (cross-service/cross-module integration events, outbox domain events, workflow signals) | `@EventListener` | `AbstractOutboxProcessor` / broker ingress dispatches synchronously inside the delivery/inbox transaction. `@EventListener` allows exceptions to propagate so failures trigger retry or dead-letter handling (guaranteeing at-least-once delivery). |
| **Direct in-memory events** (published inside an active DB transaction before commit, e.g. intra-process UI/lifecycle hooks) | `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)` | Defers execution until the active transaction commits, preventing phantom side effects if the transaction rolls back. |

## MUST

- Place cross-service / cross-module integration event contracts in the owning service group's `*-event-contract` module under `com.grab.service.contract.event.{group}.{submodule}`. These modules contain only immutable event `record`s and minimal `framework` event/security API dependencies. Translate internal `{bc}-domain` events into `*-event-contract` integration events at the outbox/service boundary — never publish internal domain event classes directly onto shared broker topics.
- Confine Kafka/Redpanda client dependencies and topic/serialization configuration to `redpanda-adapter`, `outbox-redpanda-adapter` (transitively), and service/BFF runtime assembly. Never import Kafka or `redpanda-adapter` types into `*-domain`, `*-application`, `*-adapter-persistence`, `outbox-infrastructure`, `*-event-contract`, `outbox-redpanda-adapter` production code, or BFF source code—use `com.grab.framework.messaging` ports instead.
- Keep startup manifest emissions asynchronous and non-blocking upon `ApplicationReadyEvent`; Identity registers manifests idempotently.
- Use `@EventListener` in event listener classes for all outbox-dispatched and broker-delivered integration events.
- Use `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)` ONLY for direct in-memory events published during an active database transaction.
- Event listener classes cascade work by dispatching commands via the destination service's scoped `CommandBus`.
- If historic outbox rows or JSON payloads reference legacy `com.grab.app.shared.events.*` names during migration, translate/alias them at outbox deserialization or ingress boundary into the matching `com.grab.service.contract.event.*` type.

## MUST NOT

- Block application startup or wait on asynchronous event acknowledgements (no two-way ACK sagas or thread-blocking wait loops at boot time).
- Introduce HTTP readiness filters returning 503 for startup metadata initialization.
- Use `@TransactionalEventListener` on outbox-dispatched events. It defers execution until AFTER `AbstractOutboxProcessor` commits `markPublished()`, silently breaking outbox error handling and retries.
- Fall back to silent local-only success when broker publication fails.
- Call command handlers or write domain repositories directly from event listeners. Cascading work must go through the destination service's scoped `CommandBus`.
