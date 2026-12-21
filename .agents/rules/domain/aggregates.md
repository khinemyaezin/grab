# R13. Domain Aggregates & Entities

Load when creating, modifying, or reviewing domain aggregates, aggregate roots, child entities, invariants, or domain lifecycle methods.

## Framework Base Types & Purity

- Aggregate roots extend `com.grab.framework.domain.AggregateRoot<Id>`.
- Child entities inside an aggregate boundary extend `com.grab.framework.domain.Entity<Id>`.
- Both use framework `Id` (`com.grab.framework.id.Id`) for identity (`equals`/`hashCode` is identity-based via `Entity`).
- Do NOT instantiate concrete `new CommonId(...)` inside `{bc}-domain` classes; accept `Id` from the caller/application layer (via `IdGenerator` or mapper). If a domain class needs to invoke itself or derive an instance/identity, expose a static factory method (passing the `Id` or delegating identity creation via a factory interface) rather than calling `new CommonId(...)`.
- Keep `{bc}-domain` framework-agnostic: NO Spring, JPA/Hibernate, Jackson, MapStruct, SLF4J, Lombok logging (`@Slf4j` / `lombok.extern..`), Kafka/Redpanda, or AWS SDK imports/annotations.
- Lombok `@Getter` is permitted for read-only accessors (matching `framework.domain.AggregateRoot` and `Entity`). Do NOT use `@Setter`, `@Data`, or `@Builder` on aggregates or entities when it bypasses invariant checks.

## Package Layout in `{bc}-domain`

Standardize new domain modules (and align existing ones when refactoring) under `com.{bc}.domain`:

- `aggregate/` — Aggregate root classes (and aggregate-local child entities, or `entity/` if a module already separates them).
- `valueobject/` — Immutable value objects and domain enums.
- `event/` — Internal domain event `record`s implementing `com.grab.framework.domain.Event`.
- `policy/` — Pure, stateless domain business rule policies.
- `service/` — Pure, stateless domain services spanning multiple aggregates or value objects.
- `specification/` — Pure domain predicates implementing `com.grab.framework.specification.Specification<T>`.
- `exception/` — Sealed `*DomainError` interfaces and `*DomainValidationException` subtypes.
- `port/outbound/` — Aggregate-root write repository interfaces (`{Aggregate}Repository`).

## Boundary & Consistency Rules

- **One Aggregate Per Transaction**: Each command transaction MUST mutate at most one aggregate root. Propagate side effects to other aggregates (same or different bounded context) asynchronously via domain/integration events.
- **Identity-Only Cross-Aggregate References**: Reference other aggregates (even inside the same bounded context) strictly by `Id` (for example `Id merchantId`, `Id categoryId`), never by direct Java object reference.
- **Root Is the Only Entry Point**: External callers MUST load, mutate, and persist only the aggregate root. Child entities MUST NOT be exposed for independent mutation or persisted through their own repository.
- **Encapsulation**:
  - Route every state mutation through intention-revealing domain methods reflecting ubiquitous language (e.g. `publish()`, `suspend()`, `activateVariant(...)`, not `setStatus(...)`).
  - Never expose public setters that mutate invariant-bearing fields.
  - Return unmodifiable views/copies of internal collections (`Collections.unmodifiableList(...)` / `List.copyOf(...)`).
- **Creation vs. Reconstitution**:
  - For **reconstitution from the database** (persistence mappers/assemblers rebuilding existing state), use a `public` full-state constructor directly (like `Product(id, merchantId, name, categoryId, listingCondition, status, slug, descriptions, medias, variants)`): do NOT emit domain events or apply new-instance creation behavior.
  - For **creating a new aggregate**, use named static factory methods (e.g. `create(...)`, `createDraft(...)`, `createDefaultActive(...)`, `createWebsite(...)`, `startDraft(...)`) backed by a `private` minimal creation constructor when applicable: validate creation invariants, initialize defaults, and record creation domain events via `addEvent(...)`.
  - Never call a creation factory from persistence mappers, and never emit domain events during reconstitution.
- **Domain Events**: Accumulate state-change facts inside aggregate methods via `addEvent(Event)`. Persistence write adapters drain them via `pullEvents()` (never `getDomainEvents()`). See `domain/events.md`.
- **Errors**: Throw domain exceptions carrying sealed `{Bc}DomainError` records (`com.grab.framework.exception.MessageSource`) for violated business invariants.

## Responsibility Split (Single Source of Truth)

| Rule Type | Owner |
|---|---|
| Self-validating concept without identity | Value Object (`domain/value-objects.md`) |
| Consistency invariant of a single aggregate | Aggregate Root / Child Entity (`domain/aggregates.md`) |
| Reusable / cross-aggregate stateless decision rule | Domain Policy (`domain/policies.md`) or Domain Service (`domain/domain-services.md`) |
| Business rule requiring actor/security/session context | Application Policy (`domain/policies.md`) |
| Workflow/use-case sequencing & port calls (no business rules) | Use Case Service (`{bc}-application/.../service/`) |
| Transaction demarcation & CQRS adaptation (no business rules) | CQRS Handler (`inbound/handlers.md`) |

## MUST

- Extend `AggregateRoot<Id>` for roots and `Entity<Id>` for child entities.
- Reference other aggregates solely by `Id`.
- Enforce all state invariants inside aggregate methods, value objects, or domain policies before mutating state.
- Accumulate domain events via `addEvent()` and pull them via `pullEvents()`.
- Use ubiquitous language names for aggregate methods and domain transitions.
- Pass `Id` into domain aggregates, entities, and static factory methods from callers (application/mapping layer via `IdGenerator` or mapper). When a domain class needs to construct or invoke itself, use a static factory method.

## MUST NOT

- Add Spring, JPA/Hibernate, Jackson, MapStruct, SLF4J, Lombok logging, Kafka, or AWS SDK dependencies to `{bc}-domain`.
- Reference another aggregate root directly as a field or hold mutable references to external aggregates.
- Expose public setters (`@Setter` / `set*`) or mutable internal collections on aggregates or child entities.
- Hold repositories, query ports, HTTP clients, or any I/O dependency inside aggregates or entities.
- Mutate multiple aggregate roots inside a single command transaction as a routine pattern (use events / sagas instead).
- Put business rules in CQRS handlers, use case services, controllers, HTTP adapters, or mappers.
- Emit creation domain events when reconstituting aggregates from persistence.
- Instantiate `new CommonId(...)` inside `{bc}-domain` classes; if self-invocation or derived construction is required, use the factory pattern (passing `Id` or delegating ID creation through a factory/port) instead of coupling the domain to a concrete `Id` implementation.

## Good vs. Bad Example

```java
// BAD: public setter, cross-aggregate object reference, no invariant or event
@Setter
public class Product extends AggregateRoot<Id> {
    private Category category;
    private ProductStatus status;
}

// GOOD: ID-only reference, invariant-enforcing transition, unmodifiable exposure, event recorded
public class Product extends AggregateRoot<Id> {
    private final Id merchantId;
    private Id categoryId;
    private ProductStatus status;

    public void publish(boolean hasActiveVariant) {
        if (!hasActiveVariant) {
            throw new CatalogDomainValidationException(new ProductActivationRequiresActiveVariants());
        }
        ProductStatus previousStatus = this.status;
        this.status = ProductStatus.ACTIVE;
        addEvent(new ProductStatusChangedEvent(getId(), previousStatus, this.status));
    }
}
```
