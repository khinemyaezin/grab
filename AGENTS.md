# Repository Specification & Core Invariants

> **Source of Truth**: Detailed topic rules reside in [.agents/rules/](.agents/rules/README.md).
> This document defines the **non-negotiable global architectural invariants**, the **Rule Index**, and the **Pre-Code Checklist (R21)**.

## Scope and Use

Follow every rule from `.agents/rules/` when generating, reviewing, or refactoring code. These rules override conflicting general coding conventions.
When implementing specific layers or components, inspect the dedicated rule in `.agents/rules/` or activate the relevant skill from `.agents/skills/`.

---

## Core Architectural Invariants

### 1. Hexagonal Layering & Standalone Service Topology
- **Pure Domain (`{bc}-domain`)**: Framework-agnostic. No Spring, JPA, Jackson, or MapStruct annotations. Contains aggregates, entities, value objects, domain events, domain policies, and outbound write repository ports (`port/outbound/{Domain}Repository`).
- **Application (`{bc}-application`)**: Inbound use case ports (`port/inbound/*UseCase`), use case services (`service/*Service`), outbound intra query ports (`port/outbound/*QueryPort`), outbound inter-service ports (`port/outbound/{TargetDomain}*Port`), application commands/queries/results, and read views (`model/read/*View`).
- **Persistence Adapter (`{bc}-adapter-persistence`)**: Strictly INTRA-module persistence. Outbound adapters (`*RepositoryAdapter`, `*QueryAdapter`), JPA entities, Spring Data JPA repositories, specifications, mappers/assemblers (`mapper/`), and outbox entities (`outbox/`). Never contains cross-service HTTP calls or cross-module adapters.
- **Standalone Domain Services (`service/{group}/{group}-service`)**: Independently deployable headless services (`account`, `marchendising`/`merchandising`, `channel`, `checkout`, `workflow`). No public BFF REST controllers or HATEOAS. Expose internal HTTP adapters (`internal/adapter/inbound/http/*HttpAdapter` under `/internal/v1/...`) wired to service-scoped CQRS buses.
- **Service HTTP Contracts (`service/{group}/{group}-http-contract`)**: API-only immutable Java `record`s (`*HttpRequest`, `*HttpResponse`) under `com.grab.service.contract.http.{group}.{submodule}`. Zero Spring Web, persistence, or business logic.
- **Service Event Contracts (`service/{group}/{group}-event-contract`)**: API-only immutable integration event `record`s under `com.grab.service.contract.event.{group}.{submodule}`.
- **Platform Edge & IAM (`service/seller-bff`, `service/authorization-server`)**: `seller-bff` hosts public REST controllers (`/api/v1/...`), persona DTOs, mappers, HATEOAS assemblers/links, OAuth2 Client + Redis sessions, OpenAPI, perimeter security, and its own CQRS buses (`sellerCommandBus` / `sellerQueryBus`) delegating via `*OutboundPort` -> `*HttpClientAdapter` (`WebClient`). `authorization-server` provides OAuth 2.0 / OIDC, In-IAM context selection, and SCIM provisioning backed by `account-http-contract`.
- **Platform Infrastructure Kits**: `framework`, `logger-slf4j`, `storage-adapter-s3`, `outbox-infrastructure`, `outbox-redpanda-adapter`, `scheduling-infrastructure`, `manifest-adapter-persistence`, `workflow-infrastructure`, `redpanda-adapter`.
- **Dependency Flow**: `domain` <- `application` <- `adapter-persistence` / `{group}-service`. Inner layers NEVER depend on outer layers. Domain modules NEVER depend on BFFs or `service/*`.

### 2. Strict CQRS Separation & Scoped Bus Isolation
- **Service-Scoped CQRS Buses**: Each service operates isolated `CommandBus` and `QueryBus` beans (e.g. `@Qualifier("sellerCommandBus")`, `@Qualifier("accountCommandBus")`, `@Qualifier("merchandisingCommandBus")`, `@Qualifier("channelCommandBus")`, `@Qualifier("checkoutCommandBus")`, `@Qualifier("workflowCommandBus")`). Handlers register strictly with their own service bus.
- **CommandService / Write Path (Writes)**: Dispatches `Command<R>` via `CommandBus`. Handles write operations. MUST NOT inject or dispatch `QueryBus`, nor call `QueryService` or perform queries.
- **QueryService / Read Path (Reads)**: Dispatches `Query<R>` via `QueryBus`. Handles read operations. Strictly read-only; MUST NOT dispatch `CommandBus`, nor call `CommandService` or mutate state.
- **No Cross-Calling**: `CommandService` and `QueryService` (and write/read HTTP adapters) never inject or invoke each other.
- **Controllers & HTTP Adapters**:
  - Public BFF Controllers in `seller-bff` inject only `Seller*CommandService` / `Seller*QueryService` and `*ModelAssembler`. They MUST NOT inject `CommandBus`, `QueryBus`, handlers, use cases, outbound ports, or repositories directly.
  - Domain service `*HttpAdapter`s reside strictly in `..internal.adapter.inbound.http..` and inject only the service's scoped `CommandBus`/`QueryBus` and single-operation `*HttpMapper`s.
- **Query Handlers**: Query use cases and query handlers MUST NOT inject domain write `*Repository` ports or load full aggregates. Reads go through `*QueryPort` returning view projections.

### 3. Transaction Boundaries & Database Isolation
- Each service configures one HikariCP `DataSource` (`accountDataSource`, `merchandisingDataSource`, `channelDataSource`, `checkoutDataSource`, `workflowsDataSource`), while each bounded-context module configures its own schema, Flyway history, `EntityManagerFactory`, and `PlatformTransactionManager` (`identityTransactionManager`, `merchantTransactionManager`, `customerTransactionManager`, `catalogTransactionManager`, `inventoryTransactionManager`, `pricingTransactionManager`, `salesChannelTransactionManager`, `regionTransactionManager`, `discoveryTransactionManager`, `cartTransactionManager`, `workflowsTransactionManager`).
- Use `@{Module}Transactional` for writes and `@{Module}ReadTransactional` for reads.
- Demarcate transactions on **CQRS Handlers** (`CommandHandler` / `QueryHandler`) and inbound/outbound persistence or inbox adapters. Outbound HTTP calls inside transactional flows use `Propagation.NOT_SUPPORTED`.
- **NEVER** put `@Transactional` on BFF Controllers, BFF Services, BFF Handlers, `*HttpAdapter`s, Mappers, Assemblers, or Policies.

### 4. Ports, Adapters, and Repositories
- Handlers and use cases inject **port interfaces only**, never concrete `*Adapter` or Spring Data `*JpaRepository` classes.
- **Synchronous Inter-Service Protocol**: Consumers call downstream services through application/BFF outbound ports implemented by `WebClient` + `*WebClientExecutor` adapters targeting `/internal/v1/...` endpoints using `*-http-contract` records.
- Persistence write adapter (`{Domain}RepositoryAdapter`) implements `{Domain}Repository`, injecting `{Domain}JpaRepository` + mapper/assembler, `DomainEventProducer`, and `PersistenceExecutor`.
- Persistence query adapter (`{Domain}QueryAdapter`) implements `{Domain}QueryPort`, returning application view records (`{Domain}View`), never domain aggregates or JPA entities.
- Controllers, BFF services, HTTP adapters, mappers, assemblers, and policies MUST NOT touch persistence repositories or JPA adapters.
- Domain `*Adapter` classes and `*Port` implementations MUST live under `{domain}/internal/adapter/outbound/` (never in shared or per-domain `internal/config/`). Cross-scope ownership resolution uses `ScopeTargetResolver` beans instead of cross-context query port imports.
- Spring Data JPA repositories in persistence adapters MUST NOT use native queries (`@Query(nativeQuery = true)`). Use derived query methods, JPQL, or Criteria API Specifications instead.

### 5. Database-per-Service, Multi-Schema Isolation & Cross-Service Boundaries
- **Physical & Schema Isolation**: Dedicated PostgreSQL database per service and dedicated schema per bounded context (`identity`, `merchant`, `customer`; `catalog`, `inventory`, `pricing`; `saleschannel`, `region`, `discovery`; `cart`; `authorization_server`). Zero cross-schema foreign keys, zero cross-schema JPA joins.
- Cross-service communication is permitted ONLY via:
    1. **Internal HTTP Contracts (`*-http-contract`)**: Synchronous HTTP calls via `WebClient` outbound adapters to `/internal/v1/...` inbound HTTP adapters.
    2. **Integration Events (`*-event-contract`)**: Published via schema-isolated transactional outbox (`outbox-infrastructure` / `outbox-redpanda-adapter` / `redpanda-adapter`) and consumed asynchronously via `@EventListener` with inbox receipts.
- No bounded context may directly import classes from another context's `internal/` packages.
- Cross-resource HATEOAS links in `seller-bff` use `*ApiLinks` facades under `..internal.adapter.inbound.rest.hateoas`.

### 6. DTOs, Mappers, and Types
- All DTOs, HTTP contracts, Event contracts, Commands, Queries, and Results are immutable Java `record` types.
- Request DTOs in Platform BFFs use Jakarta Bean Validation (`@NotBlank`, `@Min`, etc.).
- Response DTOs and HTTP contracts contain primitives and `String` (plus standard JDK types); never expose domain aggregates or JPA entities.
- Entity identifiers use the framework `Id` type in `{bc}-domain` and `{bc}-application` layers, not raw `String`.
- **Single-Operation Mappers**: Exactly one MapStruct mapper `abstract class` per inbound Command / Query operation, annotated with `@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)`, with methods named strictly `toCommand(...)` / `toQuery(...)` and `toResponse(...)`.

---

## Rule Index

Refer to the source files in [.agents/rules/](.agents/rules/README.md) for detailed requirements:

| ID | Topic | Source Rule File |
|:---|:---|:---|
| **R1** | Module Structure & Dependencies | [.agents/rules/architecture/module-structure.md](.agents/rules/architecture/module-structure.md) |
| **R2** | Layered Architecture & CQRS-Light | [.agents/rules/architecture/layered-cqrs.md](.agents/rules/architecture/layered-cqrs.md) |
| **R3** | Controllers & HTTP Boundaries | [.agents/rules/inbound/controllers.md](.agents/rules/inbound/controllers.md) |
| **R4** | Services & Inbound HTTP Adapters | [.agents/rules/inbound/services.md](.agents/rules/inbound/services.md) |
| **R5** | MapStruct Mappers | [.agents/rules/inbound/mappers.md](.agents/rules/inbound/mappers.md) |
| **R6** | Command, Query, and Result Records | [.agents/rules/inbound/commands-queries.md](.agents/rules/inbound/commands-queries.md) |
| **R7** | CQRS Handlers | [.agents/rules/inbound/handlers.md](.agents/rules/inbound/handlers.md) |
| **R8** | DTOs & Contract Types | [.agents/rules/inbound/dtos.md](.agents/rules/inbound/dtos.md) |
| **R9** | HATEOAS & Link Relations | [.agents/rules/inbound/hateoas.md](.agents/rules/inbound/hateoas.md) |
| **R10** | Service Communication & HTTP Contract Protocols | [.agents/rules/outbound/api-ports.md](.agents/rules/outbound/api-ports.md) |
| **R11** | Persistence Adapters & Multi-Schema JPA | [.agents/rules/outbound/persistence.md](.agents/rules/outbound/persistence.md) |
| **R12** | Infrastructure & Platform Adapters | [.agents/rules/outbound/infrastructure.md](.agents/rules/outbound/infrastructure.md) |
| **R13** | Domain Aggregates & Events | [.agents/rules/domain/aggregates.md](.agents/rules/domain/aggregates.md) |
| **R14** | Domain & Application Policies | [.agents/rules/domain/policies.md](.agents/rules/domain/policies.md) |
| **R15** | Sealed Errors & ProblemDetail Translation | [.agents/rules/platform/errors.md](.agents/rules/platform/errors.md) |
| **R16** | Transaction Demarcation | [.agents/rules/platform/transactions.md](.agents/rules/platform/transactions.md) |
| **R17** | Events, Outbox & Redpanda | [.agents/rules/platform/events.md](.agents/rules/platform/events.md) |
| **R18** | Structured Logging & Tracing | [.agents/rules/platform/logging.md](.agents/rules/platform/logging.md) |
| **R19** | Naming Conventions | [.agents/rules/conventions/naming.md](.agents/rules/conventions/naming.md) |
| **R20** | Coding Style Guidelines | [.agents/rules/conventions/coding-style.md](.agents/rules/conventions/coding-style.md) |
| **R21** | Pre-Code Generation Checklist | [.agents/rules/README.md](.agents/rules/README.md) |
| **R22** | Testing Strategy, Testcontainers & ArchUnit | [.agents/rules/testing/README.md](.agents/rules/testing/README.md) |

---

## On-Demand Skills

For multi-step implementation workflows, consult the corresponding specification guide in [.agents/rules/documentation/specification.md](.agents/rules/documentation/specification.md):
- **`specification`**: Authoring guides and templates for Domain Specs, Tech Specs, and Workflow Specs.

---

## Before Generating Code (R21 Checklist)

Verify all 27 checks before producing or changing code:

1. Public REST controllers reside strictly within Platform BFFs (`service/seller-bff` and any future BFFs) and delegate writes to `Seller*CommandService` and reads to `Seller*QueryService`. Domain services expose only internal HTTP adapters (`*HttpAdapter`) under `..internal.adapter.inbound.http..` (`/internal/v1/...`) and NEVER expose public/HATEOAS APIs.
2. Single-operation MapStruct `abstract class` mapper exists per inbound Command/Query operation, annotated with `@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)`, with methods named strictly `toCommand(...)` / `toQuery(...)` and `toResponse(...)`.
3. Command/Query records in `{bc}-application` use `Id` for identifiers, not `String`; HTTP contracts (`*-http-contract`) and BFF orchestration commands may use `String` across JSON boundaries.
4. Domain service CQRS handlers are `@Component` implementing `CommandHandler`/`QueryHandler` with module transactional annotations (`@{Module}Transactional` / `@{Module}ReadTransactional`). BFF CQRS handlers have no `@Transactional`.
5. No business logic in controller, BFF service, HTTP adapter, outbound client, or mapper. Rules live in aggregates and policies.
6. BFF controllers return `ResponseEntity<EntityModel<T>>`, `ResponseEntity<PagedModel<EntityModel<T>>>`, or `ResponseEntity<Void>`; internal `*HttpAdapter`s return raw `*-http-contract` `*HttpResponse` records.
7. Model assemblers add HATEOAS links with correct kebab-case rel naming strictly in Platform BFFs.
8. Every `PagedModel` exposes `list-{entities}` and `create-{entity}` when creation is available.
9. BFF DTOs are Java records in `dto/request/` and `dto/response/`. HTTP contracts are standalone records in `*-http-contract`. BFF outbound port DTOs are records nested inside `*OutboundPort`.
10. Errors follow the sealed `MessageSource` + `DomainException` pattern, serialized as RFC 7807 `ProblemDetail` by `InternalHttpExceptionHandler`, translated by `*WebClientExecutor` (`RemoteDomainException` / `DownstreamServiceException`), and formatted by BFF `GlobalApiExceptionHandler`.
11. Files live in the correct packages per module structure (`service/{group}/{group}-service`, `service/seller-bff`, `service/authorization-server`, `{bc}-domain|application|adapter-persistence`).
12. Non-`self` rel names are inline string literals. No `LinkRelations` class.
13. Platform BFFs host public API ingress routes (`/api/v1/...`), while domain services communicate synchronously via `*-http-contract` (`/internal/v1/...`) and `WebClient` adapters.
14. BFF controllers inject assemblers directly and call `.toModel()` / `.toCommandModel()` / `.toPageModel()` inline.
15. Logging in infra, BFF, and service layers uses `Loggers.getLogger()`, with `TraceIdFilter`, `MdcCopyingTaskDecorator`, and `ScheduledTraceContextAspect` propagating `X-Trace-Id`.
16. Intermediate variables are extracted, no nested function invocations, no comments, no inline package names, and no `var` (R20).
17. No business logic in handlers. Aggregate or policy owns business rules.
18. A handler does not call another handler directly. Cascading work goes through the scoped `CommandBus`/`QueryBus` (typically from event listeners).
19. Only handlers and use cases inject/use persistence ports and repositories. Never BFF services, controllers, HTTP adapters, mappers, assemblers, or policies.
20. Write path: command handler/use case to domain write port `{Domain}Repository`. Query list/search to application query port `{Domain}QueryPort` (implemented by `{Domain}QueryAdapter`), not `JpaRepository`. Spring Data JPA repositories MUST NOT use native queries (`nativeQuery = true`).
21. Paged search uses a specification class injected into the query adapter. Results are application view records (`{Domain}View`), not JPA entities.
22. Cross-service and cross-module integration events (`*-event-contract` under `com.grab.service.contract.event.*`) MUST be published via schema-isolated transactional outbox (`outbox-infrastructure` / `outbox-redpanda-adapter` / `redpanda-adapter`). Consuming listeners use `@EventListener` with inbox idempotency (`ProcessedEventRepository`).
23. Cross-resource HATEOAS links in Platform BFFs use `*ApiLinks` facades under `..internal.adapter.inbound.rest.hateoas` with `linkTo(methodOn(...))`. Same rel names as the owning root. No URL hardcoding.
24. Within multi-module services (e.g. `account-service`), `shared` and `internal` Modulith boundaries prohibit cross-context imports into another context's `internal/` packages.
25. Strict CQRS isolation: `CommandService` and `QueryService` (and write/read HTTP adapters) never cross-call. `CommandService` NEVER injects or invokes `QueryBus` or queries data. `QueryService` NEVER injects or invokes `CommandBus` or mutates state. Buses are strictly scoped per service (`@Qualifier("{group}CommandBus")`, `@Qualifier("sellerCommandBus")`, etc.).
26. Service communication layers: Public BFF REST + OIDC/Session (`/api/v1/...` in `seller-bff`, `authorization-server` for OAuth2/OIDC) -> Internal HTTP Contracts (`*-http-contract`, `/internal/v1/...` over `WebClient`) -> Asynchronous Outbox/Redpanda Event Choreography (`*-event-contract`). Persistence adapters are strictly intra-module.
27. Database-per-service and schema-per-module isolation (dedicated `DataSource` per service, isolated `EntityManagerFactory` / Flyway / `PlatformTransactionManager` per module, zero cross-schema joins/FKs). JPA repository and adapter tests MUST use Testcontainers with PostgreSQL (never H2), and ArchUnit tests MUST pass without violating layer boundaries, CQRS bus scoping, HTTP adapter isolation, or native query prohibitions.
