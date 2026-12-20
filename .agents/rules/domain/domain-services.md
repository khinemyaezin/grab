# R13b. Domain Services & Domain Specifications

Load when implementing reusable, multi-aggregate, or algorithmic domain logic that does not naturally fit on a single aggregate or value object.

## Domain Services (`{bc}-domain/.../service/`)

In DDD, a **Domain Service** encapsulates pure, **stateless** domain operations that do not naturally belong to a single aggregate root or value object (for example SKU generation, variant matrix matching, combination synchronization, pricing/discount calculation).

### Domain Service vs. Application Use Case Service

| Concern | Domain Service (`{bc}-domain/.../service/`) | Application Use Case Service (`{bc}-application/.../service/`) |
|---|---|---|
| Purpose | Pure domain calculation, transformation, or multi-aggregate rule | Use-case orchestration (`*UseCase`) |
| State | Strictly stateless (no mutable instance fields) | Stateless Spring-free coordinator |
| Dependencies | Domain types, value objects, policies, specs only (NO ports/repos) | Outbound ports (`{Domain}Repository`, `{Domain}QueryPort`, ACL ports) |
| I/O & Transactions | None | None (transactions live on CQRS handlers) |
| Events | May return facts/results; aggregate roots record events via `addEvent()` | Saves aggregate; persistence adapter pulls events |

### MUST

- Keep domain services **stateless** and pure (no mutable fields, no static mutable caches, no clocks/randomness unless passed in as parameters or pure strategy interfaces).
- Accept and return domain types (`AggregateRoot`, `Entity`, `ValueObject`, `Id`, domain DTO records under `service/dto/`).
- Keep all domain service interfaces and implementations framework-agnostic (zero Spring/JPA/Jackson/logging annotations).

### MUST NOT

- Inject or depend on `{Domain}Repository`, `*QueryPort`, HTTP clients, event publishers, or any `port/outbound` interface (enforced by `DomainArchRules.policiesAndServicesMustNotDependOnOutboundPorts()`).
- Put use-case orchestration, persistence calls, or transaction management inside a domain service.
- Use a domain service as a dumping ground for behavior that belongs on an aggregate root or value object (anemic domain model).

## Domain Specifications (`{bc}-domain/.../specification/`)

A **Domain Specification** is a reusable, composable business predicate implementing `com.grab.framework.specification.Specification<T>` (`boolean isSatisfiedBy(T candidate)`), such as `UniqueSkuSpec` or `VariationSizeSpec`.

### Domain Specification vs. Persistence Query Specification

- **Domain Specification** (`{bc}-domain/.../specification/`): Evaluates business rules against in-memory domain objects. Framework-agnostic. No JPA/Criteria API.
- **Persistence Specification** (`{bc}-adapter-persistence/.../specification/jpa/`): Builds SQL/JPQL Criteria API predicates for paged search/filtering. Never imported by `{bc}-domain` or `{bc}-application`.

### MUST

- Name domain specifications after the business rule they verify (e.g. `UniqueSkuSpec`, `VariationSizeSpec`).
- Keep domain specifications pure, side-effect-free, and free of repository/database dependencies.

### MUST NOT

- Import Spring Data `Specification` or `jakarta.persistence.criteria.*` into `{bc}-domain`.
- Mutate the candidate aggregate or entity inside `isSatisfiedBy(...)`.
