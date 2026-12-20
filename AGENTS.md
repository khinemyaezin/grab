# Repository Specification & Core Invariants

> **Source of Truth**: Detailed rules live in [.agents/rules/](.agents/rules/README.md). Load only the category matching the files you touch.
> Keep this file concise; the full 28-item Pre-Code Checklist (`R21`) lives exclusively in [.agents/rules/README.md](.agents/rules/README.md#before-generating-code).

## Core Architectural Invariants

1. **Hexagonal & DDD Boundaries (`R1`, `R13`–`R14`)**
   - **`{bc}-domain`**: Framework-agnostic (no Spring, JPA/Hibernate, Jackson, MapStruct, SLF4J, Lombok logging, Kafka, AWS SDK). Contains `aggregate/` (`AggregateRoot<Id>`, child `Entity<Id>`), `valueobject/` (immutable `record`s/enums), `event/` (past-tense `record`s implementing `Event`), `policy/`, `service/` (stateless), `specification/`, `exception/` (sealed `*DomainError`), and `port/outbound/` (one `{Aggregate}Repository` per root).
   - **`{bc}-application`**: Use cases (`port/inbound/*UseCase`, `service/*Service`), commands/queries/results/views (`record`s using `Id`), `*QueryPort`, and ACL ports (`{TargetDomain}{Capability}Port`). No Spring/JPA/Web/Messaging dependencies.
   - **`{bc}-adapter-persistence`**: Strictly intra-module JPA (`*RepositoryAdapter`, `*QueryAdapter`, `*JpaRepository`, Criteria Specifications, outbox/inbox). Zero native queries (`nativeQuery = true`), zero cross-schema FKs/joins.
   - **No shared domain/application across BCs**: `{bc1}-domain`/`{bc1}-application` NEVER depend on `{bc2}-domain`/`{bc2}-application`. Only `framework` technical primitives are shared.

2. **Service Topology & Communication (`R1`, `R3`, `R10`, `R17`)**
   - **Platform Edge & IAM**: `service/seller-bff` hosts public REST + HATEOAS (`/api/v1/...`), OAuth2 Client + Redis sessions, persona DTOs, and `sellerCommandBus` / `sellerQueryBus`. `service/authorization-server` handles OAuth2/OIDC and SCIM via `account-http-contract`.
   - **Headless Domain Services** (`account`, `marchendising`/`merchandising`, `channel`, `checkout`, `workflow`): Internal HTTP adapters only (`..internal.adapter.inbound.http.*HttpAdapter` at `/internal/v1/...`). No public routes, no HATEOAS.
   - **Contracts**: `*-http-contract` and `*-event-contract` contain API-only immutable Java `record`s.
   - **Cross-service rules**: Sync calls use `*-http-contract` + `WebClient` / `*WebClientExecutor` (RFC 7807 `ProblemDetail` -> `RemoteDomainException` / `DownstreamServiceException`). Async flows translate internal domain events into `*-event-contract` integration events via schema-isolated transactional outbox (`outbox-infrastructure` / `outbox-redpanda-adapter` / `redpanda-adapter`) and consume with `@EventListener` + inbox idempotency.

3. **Strict CQRS & Scoped Buses (`R2`, `R4`, `R7`)**
   - Every service uses scoped bus beans (`@Qualifier("{group}CommandBus")` / `@Qualifier("{group}QueryBus")`).
   - `CommandService` / write path NEVER calls `QueryBus` or `QueryService`. `QueryService` / read path NEVER calls `CommandBus` or `CommandService`.
   - BFF controllers inject only `Seller*CommandService` / `Seller*QueryService` and `*ModelAssembler`. Internal `*HttpAdapter`s inject only scoped buses and single-operation `*HttpMapper`s.
   - Query handlers/use cases NEVER inject `{Aggregate}Repository`; all reads use `*QueryPort` returning `*View` records.
   - No business rules in controllers, BFF services, HTTP adapters, mappers, CQRS handlers, or use case services.

4. **Transactions & Database Isolation (`R11`, `R16`)**
   - Dedicated DB per service and isolated schema/Flyway/`EntityManagerFactory`/`PlatformTransactionManager` per bounded context.
   - Demarcate transactions with `@{Module}Transactional` / `@{Module}ReadTransactional` on CQRS handlers and persistence/inbox adapters only (NEVER on BFF layers, `*HttpAdapter`, mappers, assemblers, or policies).
   - Mutate **at most one aggregate root per transaction**; cross-aggregate side effects use events/outbox. Outbound HTTP calls inside transactional flows use `Propagation.NOT_SUPPORTED`.

5. **DTOs, Mappers & Types (`R5`, `R6`, `R8`, `R15`, `R20`)**
   - All DTOs, contracts, commands, queries, results, and events are immutable Java `record`s.
   - Use `Id` in `{bc}-domain` and `{bc}-application`; `String` is allowed across HTTP/BFF JSON boundaries.
   - Single-operation MapStruct `abstract class` mappers (`@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)`) with `toCommand`/`toQuery` and `toResponse`.
   - Coding style (`R20`, always-on): intermediate variables, no nested calls (except `linkTo(methodOn(...))`), no comments, no inline package names, no `var`.

6. **Verification (`R22`)**
   - Persistence tests use Testcontainers PostgreSQL (never H2). Run targeted checks with `./mvnw test -pl {module}` (for example `./mvnw test -pl catalog-domain` or `./mvnw test -pl service/marchendising/merchandising-service`).

## Rule Index

| ID | Topic | File |
|---|---|---|
| **R1** | Module Structure & Dependencies | [.agents/rules/architecture/module-structure.md](.agents/rules/architecture/module-structure.md) |
| **R2** | Layered Architecture & CQRS-Light | [.agents/rules/architecture/layered-cqrs.md](.agents/rules/architecture/layered-cqrs.md) |
| **R3** | Controllers & HTTP Boundaries | [.agents/rules/inbound/controllers.md](.agents/rules/inbound/controllers.md) |
| **R4** | Services & Inbound HTTP Adapters | [.agents/rules/inbound/services.md](.agents/rules/inbound/services.md) |
| **R5** | MapStruct Mappers | [.agents/rules/inbound/mappers.md](.agents/rules/inbound/mappers.md) |
| **R6** | Command, Query, and Result Records | [.agents/rules/inbound/commands-queries.md](.agents/rules/inbound/commands-queries.md) |
| **R7** | CQRS Handlers | [.agents/rules/inbound/handlers.md](.agents/rules/inbound/handlers.md) |
| **R8** | DTOs & Contract Types | [.agents/rules/inbound/dtos.md](.agents/rules/inbound/dtos.md) |
| **R9** | HATEOAS & Link Relations | [.agents/rules/inbound/hateoas.md](.agents/rules/inbound/hateoas.md) |
| **R10** | Service Communication & HTTP Contracts | [.agents/rules/outbound/api-ports.md](.agents/rules/outbound/api-ports.md) |
| **R11** | Persistence Adapters & Multi-Schema JPA | [.agents/rules/outbound/persistence.md](.agents/rules/outbound/persistence.md) |
| **R12** | Infrastructure & Platform Adapters | [.agents/rules/outbound/infrastructure.md](.agents/rules/outbound/infrastructure.md) |
| **R13** | Domain Aggregates & Entities | [.agents/rules/domain/aggregates.md](.agents/rules/domain/aggregates.md) |
| **R13a** | Value Objects | [.agents/rules/domain/value-objects.md](.agents/rules/domain/value-objects.md) |
| **R13b** | Domain Services & Specifications | [.agents/rules/domain/domain-services.md](.agents/rules/domain/domain-services.md) |
| **R13c** | Domain Events vs. Integration Events | [.agents/rules/domain/events.md](.agents/rules/domain/events.md) |
| **R13d** | Domain Repositories, Bounded Contexts & ACL | [.agents/rules/domain/repositories-and-acl.md](.agents/rules/domain/repositories-and-acl.md) |
| **R14** | Domain & Application Policies | [.agents/rules/domain/policies.md](.agents/rules/domain/policies.md) |
| **R15** | Sealed Errors & ProblemDetail Translation | [.agents/rules/platform/errors.md](.agents/rules/platform/errors.md) |
| **R16** | Transaction Demarcation | [.agents/rules/platform/transactions.md](.agents/rules/platform/transactions.md) |
| **R17** | Events, Outbox & Redpanda | [.agents/rules/platform/events.md](.agents/rules/platform/events.md) |
| **R18** | Structured Logging & Tracing | [.agents/rules/platform/logging.md](.agents/rules/platform/logging.md) |
| **R19** | Naming Conventions | [.agents/rules/conventions/naming.md](.agents/rules/conventions/naming.md) |
| **R20** | Coding Style Guidelines | [.agents/rules/conventions/coding-style.md](.agents/rules/conventions/coding-style.md) |
| **R21** | Pre-Code Checklist (28 items) | [.agents/rules/README.md](.agents/rules/README.md#before-generating-code) |
| **R22** | Testing Strategy, Testcontainers & ArchUnit | [.agents/rules/testing/README.md](.agents/rules/testing/README.md) |

## On-Demand Skills

- **`specification`** ([.agents/skills/specification/SKILL.md](.agents/skills/specification/SKILL.md)): Pre-implementation templates and workflow for Feature, Domain, Workflow, and Tech specs in `grab/docs/spec/`.
