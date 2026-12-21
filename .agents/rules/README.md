# Architectural Rules

Follow every rule in this directory when generating, reviewing, or refactoring code. These rules override conflicting general coding conventions.

Load `README.md` first. Then load only the category that matches the files you touch. Load related categories when a change crosses a boundary (for example handler + domain + persistence).

Do not invent diagrams. Do not add pictures. Use the MUST / MUST NOT lists as the source of truth.

## Categories

| Category | Path | Load when |
|---|---|---|
| Architecture | `architecture/` | Module layout, service boundaries, dependencies, layers, CQRS flow, bus scoping |
| Inbound | `inbound/` | BFF REST controllers, internal HTTP adapters, services, mappers, commands, queries, handlers, DTOs, HATEOAS |
| Outbound | `outbound/` | HTTP contracts & `WebClient` adapters, persistence adapters, multi-schema JPA, infrastructure |
| Domain | `domain/` | Aggregates, entities, value objects, domain services, specifications, domain events, repositories/ACL, policies |
| Platform | `platform/` | Errors, transactions, events, outbox/Redpanda, logging & tracing |
| Conventions | `conventions/` | Naming, coding style |
| Testing | `testing/` | JPA repository integration tests (Testcontainers), ArchUnit architecture conformance |

## Rule index

| ID | File |
|---|---|
| R1 | `architecture/module-structure.md` |
| R2 | `architecture/layered-cqrs.md` |
| R3 | `inbound/controllers.md` |
| R4 | `inbound/services.md` |
| R5 | `inbound/mappers.md` |
| R6 | `inbound/commands-queries.md` |
| R7 | `inbound/handlers.md` |
| R8 | `inbound/dtos.md` |
| R9 | `inbound/hateoas.md` |
| R10 | `outbound/api-ports.md` |
| R11 | `outbound/persistence.md` |
| R12 | `outbound/infrastructure.md` |
| R13 | `domain/aggregates.md` |
| R13a | `domain/value-objects.md` |
| R13b | `domain/domain-services.md` |
| R13c | `domain/events.md` |
| R13d | `domain/repositories-and-acl.md` |
| R14 | `domain/policies.md` |
| R15 | `platform/errors.md` |
| R16 | `platform/transactions.md` |
| R17 | `platform/events.md` |
| R18 | `platform/logging.md` |
| R19 | `conventions/naming.md` |
| R20 | `conventions/coding-style.md` |
| R21 | this file, section "Before generating code" |
| R22 | `testing/README.md` |

## Before generating code

Verify all of the following before producing or changing code:

1. Public REST controllers reside strictly within Platform BFFs (`service/seller-bff` and any future BFFs) and delegate writes to `Seller*CommandService` and reads to `Seller*QueryService`. Domain services expose only internal HTTP adapters (`*HttpAdapter`) under `..internal.adapter.inbound.http..` (`/internal/v1/...`) and NEVER expose public/HATEOAS APIs.
2. Single-operation MapStruct `abstract class` mapper exists per inbound Command/Query operation, annotated with `@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)`, with methods named strictly `toCommand(...)` / `toQuery(...)` and `toResponse(...)`.
3. Command/Query records in `{bc}-application` use `Id` for identifiers, not `String`; HTTP contracts (`*-http-contract`) and BFF orchestration commands may use `String` across JSON boundaries.
4. Domain service CQRS handlers are `@Component` implementing `CommandHandler`/`QueryHandler` with module transactional annotations (`@{Module}Transactional` / `@{Module}ReadTransactional`). BFF CQRS handlers have no `@Transactional`.
5. No business logic in controller, BFF service, HTTP adapter, outbound client, mapper, CQRS handler, or use case service. Business rules live in value objects, aggregates, domain services, and policies (R13–R14).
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
16. Intermediate variables are extracted, no nested function invocations, no comments, no inline package names, no `var`, and no `new CommonId(...)` in production code outside `UuidGenerator` — use `IdGenerator` or `IdMapper` (R20).
17. No business logic in CQRS handlers or use case services. Value objects, aggregates, domain services, and policies own business rules; use cases orchestrate them and handlers demarcate transactions.
18. A handler does not call another handler directly. Cascading work goes through the scoped `CommandBus`/`QueryBus` (typically from event listeners).
19. Only handlers and use cases inject/use persistence ports and repositories. Never BFF services, controllers, HTTP adapters, mappers, assemblers, or policies.
20. Write path: command use case/handler to domain write port `{Aggregate}Repository` (one per aggregate root, never child entities). Query list/search/get to application query port `{Domain}QueryPort` (implemented by `{Domain}QueryAdapter`), not `{Domain}Repository` or `JpaRepository`. Spring Data JPA repositories MUST NOT use native queries (`nativeQuery = true`).
21. Paged search uses a specification class injected into the query adapter, referencing `@StaticMetamodel` entity meta classes (`.../entity/meta/{Entity}_`) instead of hardcoded attribute/column name strings. Results are application view records (`{Domain}View`), not JPA entities.
22. Internal domain events (`{bc}-domain/.../event/`, `record` implementing `Event`) are accumulated via `addEvent()` and drained via `pullEvents()`, then translated at the boundary into `*-event-contract` integration events (`com.grab.service.contract.event.*`). Cross-service and cross-module integration events MUST be published via schema-isolated transactional outbox (`outbox-infrastructure` / `outbox-redpanda-adapter` / `redpanda-adapter`). Consuming listeners use `@EventListener` with inbox idempotency (`ProcessedEventRepository` / `AbstractIntegrationEventListener`).
23. Cross-resource HATEOAS links in Platform BFFs use `*ApiLinks` facades under `..internal.adapter.inbound.rest.hateoas` with `linkTo(methodOn(...))`. Same rel names as the owning root. No URL hardcoding.
24. Within multi-module services (e.g. `account-service`), `shared` and `internal` Modulith boundaries prohibit cross-context imports into another context's `internal/` packages.
25. Strict CQRS isolation: `CommandService` and `QueryService` (and write/read HTTP adapters) never cross-call. `CommandService` NEVER injects or invokes `QueryBus` or queries data. `QueryService` NEVER injects or invokes `CommandBus` or mutates state. Buses are strictly scoped per service (`@Qualifier("{group}CommandBus")`, `@Qualifier("sellerCommandBus")`, etc.).
26. Service communication layers: Public BFF REST + OIDC/Session (`/api/v1/...` in `seller-bff`, `authorization-server` for OAuth2/OIDC) -> Internal HTTP Contracts (`*-http-contract`, `/internal/v1/...` over `WebClient`) -> Asynchronous Outbox/Redpanda Event Choreography (`*-event-contract`). Persistence adapters are strictly intra-module.
27. Database-per-service and schema-per-module isolation (dedicated `DataSource` per service, isolated `EntityManagerFactory` / Flyway / `PlatformTransactionManager` per module, zero cross-schema joins/FKs). JPA repository and adapter tests MUST use Testcontainers with PostgreSQL (never H2), and ArchUnit tests MUST pass without violating layer boundaries, CQRS bus scoping, HTTP adapter isolation, or native query prohibitions.
28. DDD aggregate & context integrity: aggregates extend `AggregateRoot<Id>` (children `Entity<Id>`), reference other aggregates strictly by `Id`, mutate at most one aggregate per transaction, expose no public setters or mutable collections, and use immutable `record` value objects (see `R13`). `{bc1}-domain`/`{bc1}-application` never depend on `{bc2}-domain`/`{bc2}-application`; cross-context data is translated through ACL ports/adapters.
