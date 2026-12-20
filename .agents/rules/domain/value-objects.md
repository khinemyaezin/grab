# R13a. Value Objects

Load when modeling immutable domain concepts, identifiers, statuses, keys, measurements, or removing primitive obsession in `{bc}-domain`.

## Core Principles

- A Value Object has **no identity**, is **immutable**, and is compared by **value equality** (`equals` / `hashCode` over all attributes).
- Prefer Java `record` types for value objects (preferred over mutable classes or extending `com.grab.framework.domain.ValueObject` with hand-rolled boilerplate).
- Validate all invariants in the **compact constructor** so an invalid value object cannot exist in memory.
- Attach cohesive, side-effect-free domain behavior directly to the value object (for example `ProductMediaKey.isOwnedBy(Id)`, `promoteToProduct(Id)`).
- Domain enums representing constrained states or classifications belong in `valueobject/` and may hold transition rules (e.g. `canTransitionTo(...)`).

## Location

Path: `{bc}-domain/src/main/java/com/{bc}/domain/valueobject/`

## MUST

- Make every value object immutable (Java `record`, or `final` class with `private final` fields and defensive copies for collections).
- Validate invariants on construction (non-null, non-blank, range/format/path-safety checks); prefer throwing `{Bc}DomainError`-backed domain exceptions for business rule failures or `IllegalArgumentException` only for impossible programming errors.
- Make defensive copies of any collection components in compact constructors (`items = items == null ? List.of() : List.copyOf(items)`).
- Use `com.grab.framework.id.Id` for entity/aggregate references (not raw `String`).
- Use ubiquitous language names representing domain concepts (e.g. `ProductMediaKey`, `ListingCondition`, `VariantCombination`, `Money`).

## MUST NOT

- Extend `Entity` or `AggregateRoot` or carry a surrogate/mutable `id`.
- Expose setters, mutator methods, or mutable internal collections.
- Pass raw `String`/`int`/`BigDecimal` across domain APIs when a concept carries validation, formatting, unit, or ownership rules (primitive obsession).
- Depend on Spring, JPA (`@Embeddable`), Jackson, MapStruct, repositories, or external services.
- Embed JPA mapping annotations inside `{bc}-domain` value objects; map them to columns or `@Embeddable` types inside `{bc}-adapter-persistence`.

## Good vs. Bad Example

```java
// BAD: mutable class with JPA annotation and unvalidated raw string
@Embeddable
public class ProductMediaKey {
    public String value;
}

// GOOD: immutable record with self-validation and domain behavior
public record ProductMediaKey(String value) {
    public ProductMediaKey {
        if (value == null || value.isBlank() || value.contains("..")) {
            throw new IllegalArgumentException("Invalid storageKey");
        }
    }

    public boolean isOwnedBy(Id merchantId) {
        String prefix = "merchants/" + merchantId.getValue() + "/";
        return value.startsWith(prefix);
    }
}
```
