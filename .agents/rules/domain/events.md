# R13c. Domain Events vs. Integration Events

Load when creating, emitting, translating, or consuming domain events in `{bc}-domain` or cross-service integration events in `*-event-contract`.

## Two Distinct Event Types

| Aspect | Domain Event | Integration Event |
|---|---|---|
| Location | `{bc}-domain/.../event/` | `service/{group}/{group}-event-contract/.../event/{group}/{domain}/` |
| Scope | Strictly inside one bounded context (internal fact) | Published across bounded contexts / standalone services |
| Naming | Past-tense fact: `{Entity}{PastTenseVerb}Event` (e.g. `ProductPublishedToChannelEvent`, `ProductDeletedEvent`) | Past-tense contract: `{EventName}IntegrationEvent` |
| Contract | Java `record` implementing `com.grab.framework.domain.Event` | Immutable Java `record` with primitive/`String`/standard JDK fields |
| Ownership | Owned by the aggregate root emitting it via `addEvent(...)` | Versioned public contract owned by the publishing service group |
| Stability | Free to refactor with the domain model | Backward-compatible public schema across services |

## Translation Boundary (Anti-Corruption)

1. An aggregate root records **domain events** via `addEvent(...)` when a valid state transition completes.
2. The persistence write adapter (`{Domain}RepositoryAdapter`) drains events via `aggregate.pullEvents()` inside the same local module transaction and hands them to `DomainEventProducer`.
3. Cross-service / cross-module publication MUST translate internal domain events into `*-event-contract` **integration event** records at the outbox/service boundary (never serialize raw `{bc}-domain` event types directly onto shared broker topics).
4. See `platform/events.md` (R17) for outbox relay, Redpanda transport, inbox idempotency, and `@EventListener` rules.

## MUST

- Make every domain event an immutable Java `record` implementing `com.grab.framework.domain.Event`.
- Name events in **past tense** describing something that already happened (never command-style imperatives like `DeleteProductEvent` or `PublishProductEvent`).
- Include only the aggregate `Id` and minimal immutable snapshot facts (IDs, value objects, primitives, timestamps) required by consumers.
- Make defensive copies of collection fields in compact constructors (`List.copyOf(...)`).
- Translate internal domain events to `*-event-contract` integration events before publishing outside the owning bounded context.

## MUST NOT

- Put mutable `AggregateRoot`, child `Entity`, or JPA entity references on domain events or integration events.
- Emit domain events before invariant validation succeeds, or emit creation events during persistence reconstitution.
- Depend on `*-event-contract`, Kafka, Redpanda, or `outbox-infrastructure` inside `{bc}-domain`.
- Use `getDomainEvents()` (does not exist); `AggregateRoot` exposes `addEvent()`, `pullEvents()`, and `getEvents()`.
- Expose internal `{bc}-domain` event classes directly as cross-service broker payloads.

## Good vs. Bad Example

```java
// BAD: command-style name, mutable aggregate leaked onto event
public record DeleteProductEvent(Product product) implements Event {}

// GOOD: past-tense immutable fact with IDs and defensive copy
public record ProductDeletedEvent(Id productId, Id categoryId, List<Id> variantIds) implements Event {
    public ProductDeletedEvent {
        variantIds = variantIds == null ? List.of() : List.copyOf(variantIds);
    }
}
```
