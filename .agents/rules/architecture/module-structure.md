# R1. Module Structure and Dependencies

Load when adding a module, changing package layout, or wiring service dependencies.

## Layout

- **Multi-Module Topology**:
  - Pure Domain: `{name}-domain/` (e.g. `catalog-domain`, `cart-domain`, `inventory-domain`)
  - Application: `{name}-application/` (e.g. `catalog-application`, `pricing-application`)
  - Persistence Adapter: `{name}-adapter-persistence/` (e.g. `catalog-adapter-persistence`, `discovery-persistence-adapter`)
  - Infrastructure & Platform: `framework/`, `logger-slf4j/`, `storage-adapter-s3/`, `outbox-infrastructure/`, `outbox-redpanda-adapter/`, `scheduling-infrastructure/`, `manifest-adapter-persistence/`, `workflow-infrastructure/`, `redpanda-adapter/`
  - **Standalone Services (`service/`)**:
    - **Platform Edge & IAM**:
      - `service/seller-bff/`: Seller Platform BFF (`com.grab.service.sellerbff`, REST `/api/v1/...`, OAuth2 Client + Redis sessions + Resource Server, HATEOAS, seller CQRS buses `sellerCommandBus` / `sellerQueryBus`, outbound HTTP client adapters).
      - `service/authorization-server/`: Dedicated OAuth 2.0 / OIDC Authorization Server (`com.grab.service.authorizationserver`, In-IAM context selection, SCIM provisioning, Redis sessions, PostgreSQL `authorization` DB) integrating with `account-service` via `account-http-contract`.
    - **Headless Domain Services** (No public BFF REST controllers or HATEOAS; internal HTTP adapters only):
      - `service/account/` (`account-http-contract`, `account-event-contract`, `account-service`): `identity`, `merchant`, `customer` domains.
      - `service/marchendising/` (`merchandising-http-contract`, `merchandising-event-contract`, `merchandising-service`, package `com.grab.service.merchandising`): `catalog`, `inventory`, `pricing` domains.
      - `service/channel/` (`channel-http-contract`, `channel-event-contract`, `channel-service`): `saleschannel`, `region`, `discovery` domains.
      - `service/checkout/` (`checkout-http-contract`, `checkout-event-contract`, `checkout-service`): `cart` domain (and future `order`, `payment` modules).
      - `service/workflow/` (`workflow-http-contract`, `workflow-event-contract`, `workflow-service`): Core saga workflow orchestration engine built on `workflow-infrastructure`.

- **Dependency Direction (Hexagonal / Ports & Adapters)**:
  - `framework` <- `{name}-domain`
  - `{name}-domain` <- `{name}-application`
  - `{name}-domain` + `{name}-application` <- `{name}-adapter-persistence`
  - `framework` <- `{group}-http-contract` and `{group}-event-contract` (API-only; no adapters, handlers, repositories, or business logic)
  - `{group}-service` depends on its `{name}-application`, `{name}-adapter-persistence`, `{group}-http-contract`, `{group}-event-contract`, and consumed downstream `*-http-contract` / `*-event-contract` artifacts.
  - `seller-bff` depends on `framework`, `logger-slf4j`, downstream `*-http-contract` modules, and (as runtime broker transport assembly only, never imported in BFF source code) `redpanda-adapter` for consuming best-effort UI push streams via `framework.messaging` (`provided`-scoped `*-application` dependencies, if used for shared value/enum types, MUST be excluded from runtime packaging and NEVER used to bypass HTTP contracts).
  - **BFFs NEVER import domain `internal/` packages or domain JPA persistence adapters.**
  - **Domain services NEVER depend on BFFs (`seller-bff`) or expose public/HATEOAS APIs (`EntityModel`, `PagedModel`, `/api/...`).**
  - **Bounded contexts NEVER share domain/application modules**: `{bc1}-domain` MUST NOT depend on `{bc2}-domain` or `{bc2}-application`; `{bc1}-application` MUST NOT depend on `{bc2}-domain` or `{bc2}-application`. Only technical primitives in `framework` are shared across contexts.

## Service & Module Boundaries

- Each service is an independently deployable Spring Boot application with its own database and process boundary.
- Within multi-context services (e.g. `account-service`, `merchandising-service`, `channel-service`), bounded contexts reside in `com.grab.service.{group}.{domain}` with implementation details under `internal/`. Where Spring Modulith markers are used inside a service (e.g. `com.grab.service.account.shared` and `internal` marked `@ApplicationModule(type = ApplicationModule.Type.OPEN)`), modules MUST NOT import another context's `internal/` packages.
- Cross-service communication is permitted ONLY via:
  1. **Internal HTTP Contracts (`*-http-contract`)**: Synchronous HTTP calls between services or from BFFs via `WebClient` outbound adapters to `/internal/v1/...` inbound HTTP adapters.
  2. **Asynchronous Integration Events (`*-event-contract`)**: Published via transactional outbox (`outbox-infrastructure`, dispatched via `outbox-redpanda-adapter` + `redpanda-adapter` or in-process `ApplicationEventPublisher`) and consumed via `@EventListener` with inbox idempotency.

## Contracts & Public Packages

- **HTTP Contracts (`service/{group}/{group}-http-contract/`)**: Immutable Java `record` DTOs under `com.grab.service.contract.http.{group}.{submodule}`. No Spring Web MVC, persistence, adapters, handlers, or business logic.
- **Event Contracts (`service/{group}/{group}-event-contract/`)**: Immutable integration event `record`s under `com.grab.service.contract.event.{group}.{submodule}`. Depend only on `framework` event/security APIs. Module-internal domain events stay inside their respective `{name}-domain` module.
- **HATEOAS Links**: Reside strictly in Platform BFFs (e.g. `service/seller-bff/.../adapter/inbound/rest/hateoas/*ApiLinks.java`). See `inbound/hateoas.md`.

## Layer Contents

- **Domain (`{name}-domain/`)**: Pure domain logic. No Spring, JPA/Hibernate, Jackson, MapStruct, SLF4J, Lombok logging, Kafka, or AWS SDK dependencies. Contains `aggregate/` (roots & child entities), `valueobject/` (immutable records & domain enums), `event/` (domain event records implementing `Event`), `policy/` (stateless domain policies), `service/` (stateless domain services), `specification/` (pure domain predicates), `exception/` (sealed `*DomainError` interfaces), and `port/outbound/` (aggregate-root write repository ports `{Aggregate}Repository`). See `domain/*.md`.
- **Application (`{name}-application/`)**: Inbound use case ports (`port/inbound/*UseCase`), use case services (`service/*Service`), outbound intra query ports (`port/outbound/*QueryPort`), outbound inter-service ports (`port/outbound/{TargetDomain}*Port`), application commands/queries, and read views (`model/read/*View`).
- **Persistence Adapter (`{name}-adapter-persistence/`)**: Strictly INTRA-module persistence. Outbound persistence adapters (`adapter/*RepositoryAdapter`, `adapter/*QueryAdapter`, `adapter/*PersistenceExecutor`), JPA entities, Spring Data JPA repositories (`repository/jpa/*JpaRepository`), specifications (`specification/jpa/`), mappers/assemblers (`mapper/`), outbox entities/events (`outbox/`), and Spring bean configuration (`config/*PersistenceConfig`). Never contains cross-service or cross-module HTTP/adapter calls.
- **Infrastructure (`storage-adapter-s3/`, `outbox-infrastructure/`, `outbox-redpanda-adapter/`, `scheduling-infrastructure/`, `manifest-adapter-persistence/`, `workflow-infrastructure/`, `redpanda-adapter/`)**: Technical platform adapters implementing `framework` ports.
- **Platform BFF (`service/seller-bff/src/main/java/com/grab/service/sellerbff/`)**: Inbound REST controllers (`internal/adapter/inbound/rest/controller/`), request/response DTOs (`dto/`), mappers (`mapper/`), BFF CQRS command/query services (`service/`), HATEOAS assemblers (`assembler/`) and link facades (`hateoas/`), security perimeter & OIDC client (`security/`), BFF CQRS buses/handlers (`internal/command/`, `internal/query/`), outbound ports (`port/outbound/`), and outbound HTTP client adapters (`internal/adapter/outbound/http/`).
- **Domain Service Runtimes (`service/{group}/{group}-service/src/main/java/com/grab/service/{group}/`)**: Service-scoped CQRS buses (`internal/config/{Group}BusConfig`), shared datasource (`internal/config/{Group}DataSourceConfig`), tracing config (`internal/config/tracing/`), internal HTTP exception handler (`internal/adapter/inbound/http/exception/InternalHttpExceptionHandler`), and per-domain `{domain}/` packages containing internal inbound HTTP adapters (`internal/adapter/inbound/http/*HttpAdapter`), single-operation HTTP mappers (`internal/adapter/inbound/http/mapper/*HttpMapper`), outbound HTTP/event/persistence adapters (`internal/adapter/outbound/`), CQRS command/query handlers (`internal/command/handler/`, `internal/query/handler/`), module datasource/Flyway/outbox configs (`internal/config/`), and module transactional annotations (`@{Module}Transactional`, `@{Module}ReadTransactional`).
