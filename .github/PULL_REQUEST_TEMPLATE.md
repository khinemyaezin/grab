## Summary

## Bounded Context & Subdomain
- **Target Bounded Context:** 
- **Subdomain Type:** Core / Supporting / Generic

---

## Domain-Driven Design (DDD) Review Checklist

### 1. Ubiquitous Language & Naming
- [ ] **Domain terminology:** Class, method, and event names match our domain glossary (no generic `*Manager`, `*Helper`, or `*Util` classes in the domain layer).
- [ ] **Intent-revealing behavior:** State changes use explicit domain actions (e.g., `order.cancel(reason)`) rather than generic CRUD setters (`order.setStatus(...)`).

### 2. Domain Purity & Architecture
- [ ] **Zero infrastructure dependencies:** Domain files (`domain/**`) contain zero imports from ORMs (`Prisma`, `TypeORM`, `Hibernate`/`JPA`), web frameworks (`Express`, `NestJS`, `Spring Web`), or external SDKs.
- [ ] **Thin Application Layer:** Use-case handlers/Application Services only orchestrate (fetch -> invoke domain method -> persist -> publish events) and contain no business rules or `if/else` domain validations.
- [ ] **Automated architecture checks pass:** CI boundary checks (`eslint-plugin-boundaries` / `ArchUnit`) report zero layer or cross-context violations.

### 3. Entities & Value Objects
- [ ] **Rich domain behavior:** Business rules live inside Entities and Value Objects rather than external procedural services (no Anemic Domain Models).
- [ ] **Immutable Value Objects:** Value Objects use `readonly` / `final` fields, expose no setters, and return new instances on modification.
- [ ] **Self-validating invariants:** Constructors or factory methods enforce business invariants so invalid objects cannot be instantiated.
- [ ] **No primitive obsession:** Domain concepts (IDs, money, emails, date ranges) are wrapped in Value Objects rather than passed as raw `string` or `number` primitives.

### 4. Aggregates & Transactions
- [ ] **Root-only mutations:** External callers interact strictly with the Aggregate Root; internal child entities/collections are encapsulated and never mutated directly.
- [ ] **ID-only cross-aggregate references:** Aggregates reference other Aggregates exclusively by their typed `ID` Value Object, never by holding direct object references.
- [ ] **Single-aggregate transactions:** Each database transaction modifies at most **one** Aggregate Root; cross-aggregate side effects use Domain Events.
- [ ] **1:1 Repository alignment:** Repositories exist strictly for Aggregate Roots (no repositories for child entities or Value Objects).

### 5. Bounded Contexts & Events
- [ ] **Context isolation:** No direct imports of internal Entities, Value Objects, or DB schemas from other Bounded Contexts (integrations use Domain Events, public contracts, or an Anti-Corruption Layer).
- [ ] **Past-tense Domain Events:** Events are named as immutable past facts (e.g., `OrderSubmitted`) and carry serializable payloads rather than live Aggregate references.

---

## Testing & Verification
- [ ] **Domain unit tests:** Business invariants, edge cases, and state transitions are tested purely in memory without database or framework mocks.
- [ ] **Integration / Contract tests:** Repository persistence and cross-context event handlers/ACL mappings are verified.