# R2. Layered Architecture and CQRS-Light

Load when adding or changing an HTTP endpoint, BFF orchestration, internal service HTTP adapter, command/query flow, or layer responsibility.

## Layers

| Layer | Location | Responsibility |
|---|---|---|
| BFF Controller | `service/{bff}/.../adapter/inbound/rest/controller/` | Public HTTP in/out (`/api/v1/...`). Persona-tailored DTOs. Delegates to `Seller*CommandService` or `Seller*QueryService`. Returns `ResponseEntity<EntityModel<T>>` or `ResponseEntity<PagedModel<EntityModel<T>>>`. No business logic. |
| BFF Service | `service/{bff}/.../adapter/inbound/rest/service/` | Thin REST boundary (`*CommandService` / `*QueryService`). Maps REST DTOs via single-operation mappers and dispatches via BFF `CommandBus` (`sellerCommandBus`) or `QueryBus` (`sellerQueryBus`). |
| BFF CQRS Handler | `service/{bff}/.../internal/command/handler/` and `query/handler/` | Orchestrates calls to BFF outbound ports (`port/outbound/*OutboundPort`) for one or more downstream services. No `@Transactional` or DB access. |
| BFF Outbound HTTP Client | `service/{bff}/.../adapter/outbound/http/*HttpClientAdapter` | Implements BFF `*OutboundPort` using `WebClient` + `WebClientExecutor`, mapping to/from `*-http-contract` records via `*HttpClientMapper`. |
| Internal HTTP Adapter | `service/{group}/{group}-service/.../adapter/inbound/http/*HttpAdapter` | Service HTTP boundary (`/internal/v1/...`). Maps `*HttpRequest` via single-operation `*HttpMapper`, dispatches to group-scoped CQRS bus (`{group}CommandBus` / `{group}QueryBus`), and returns `*HttpResponse` record. |
| Internal HTTP Mapper | `service/{group}/{group}-service/.../adapter/inbound/http/mapper/*HttpMapper` | Single-operation MapStruct abstract class handling one command/query operation via `toCommand(...)` / `toQuery(...)` and `toResponse(...)`. |
| CQRS Handler | `service/{group}/{group}-service/.../command/handler/` and `query/handler/` | CQRS adapter: `@Component` implementing `CommandHandler<C,R>` / `QueryHandler<Q,R>` with module transactional annotation (`@{Module}Transactional` / `@{Module}ReadTransactional`); delegates to inbound `*UseCase.execute(...)`. |
| Service CQRS Bus | `service/{group}/{group}-service/.../internal/config/{Group}BusConfig.java` | Group-scoped `CommandBus` and `QueryBus` bean definitions filtering handlers within the service package. |
| Use Case | `{bc}-application/port/inbound/*UseCase` + `{bc}-application/service/*Service` | Framework-agnostic use case orchestration (loads aggregates, invokes policies/domain services, persists via ports; no business rules). Wired via `{Domain}UseCaseConfig`. |
| Policy | `{name}-domain/.../policy/`, `{name}-application/.../policy/`, or `{group}-service/.../{module}/internal/policy/` | Encodes stateless domain or application business rules. See `domain/policies.md`. |
| Domain | `{name}-domain/` | Pure domain aggregates, child entities, value objects, stateless domain services, specifications, domain events, sealed domain errors, and aggregate-root write ports (`port/outbound/{Aggregate}Repository`). Framework-agnostic. |
| Application | `{name}-application/` | Commands, queries, inbound/outbound ports, read models, use case services. |
| Persistence Adapter | `{bc}-adapter-persistence/` | Outbound persistence adapters, Spring Data JPA repositories, Criteria Specifications, outbox entities. Targets isolated module schema. |

## Microservice HTTP & CQRS Data Flow

```mermaid
sequenceDiagram
    autonumber
    actor Client
    participant BFF as BFF Controller & Service
    participant BffBus as BFF CQRS Bus & Handler
    participant HttpClient as BFF HttpClientAdapter
    participant HttpIn as Service HttpAdapter (/internal/v1)
    participant Mapper as Single-Op HttpMapper
    participant Bus as Service CQRS Bus
    participant Handler as CQRS Handler
    participant UseCase as Inbound UseCase
    participant DB as Module Schema DB

    Client->>BFF: Public HTTP Request (/api/v1/...)
    BFF->>BffBus: Dispatch BFF Command / Query
    BffBus->>HttpClient: Invoke *OutboundPort
    HttpClient->>HttpIn: Internal HTTP (*HttpRequest)
    HttpIn->>Mapper: toCommand(req) / toQuery(req)
    Mapper-->>HttpIn: Command<R> / Query<R>
    HttpIn->>Bus: dispatch(command / query)
    Bus->>Handler: handle(command / query) [Module @*Transactional]
    Handler->>UseCase: execute(command / query)
    UseCase->>DB: Domain Repository / Query Port
    DB-->>UseCase: Aggregate / View Projection
    UseCase-->>Handler: Result
    Handler-->>Bus: Result
    Bus-->>HttpIn: Result
    HttpIn->>Mapper: toResponse(result)
    Mapper-->>HttpIn: *HttpResponse
    HttpIn-->>HttpClient: HTTP 200/201 (*HttpResponse)
    HttpClient-->>BffBus: Outbound Result
    BffBus-->>BFF: Outbound Result
    BFF-->>Client: ResponseEntity<EntityModel<ResponseDto>>
```

1. **BFF Ingress (`seller-bff`)**: Client sends public HTTP request to `/api/v1/...`. Controller delegates to `Seller*CommandService` or `Seller*QueryService`.
2. **BFF CQRS Dispatch**: BFF service maps the REST DTO and dispatches on `sellerCommandBus` / `sellerQueryBus` to a BFF handler, which calls `*OutboundPort` -> `*HttpClientAdapter`.
3. **Internal HTTP Call**: `*HttpClientAdapter` calls the target domain service's `/internal/v1/...` endpoint using `*-http-contract` records over `WebClient`.
4. **Domain Service Inbound Adapter**: `*HttpAdapter` invokes its single-operation `*HttpMapper` (`toCommand` / `toQuery`) and dispatches via the service's scoped `{group}CommandBus` / `{group}QueryBus`.
5. **CQRS Handler & Use Case**: Handler demarcates the module's transactional boundary (`@IdentityTransactional`, `@CatalogTransactional`, etc.) and executes inbound `*UseCase`. The use case orchestrates domain aggregates, value objects, domain services, and policies (ideally mutating at most one aggregate root per transaction).
6. **Persistence**: UseCase loads/saves aggregate via `{Domain}Repository` or reads view via `{Domain}QueryPort` against the module's isolated schema.
7. **Response Assembly**: Domain service returns `*HttpResponse`; BFF maps it to a persona-tailored Response DTO and assembles HATEOAS `EntityModel` / `PagedModel`.

## CQRS Separation & Bus Isolation Rules

- **Strict Pipeline Independence**: The Command pipeline (write) and Query pipeline (read) are strictly isolated in both BFFs and domain services. They must not cross-call.
- **Scoped Bus Isolation**:
  - No global bus injection. Every adapter, service, and handler must bind to its service-scoped bus bean (e.g. `@Qualifier("sellerCommandBus")`, `@Qualifier("accountCommandBus")`, `@Qualifier("merchandisingCommandBus")`, `@Qualifier("channelCommandBus")`, `@Qualifier("checkoutCommandBus")`, `@Qualifier("workflowCommandBus")`).
  - Handlers belonging to one service must never be registered with another service's bus.
- **CommandService / Write Path Cannot Query**: `CommandService` and write HTTP adapters MUST NOT inject, invoke, or dispatch via `QueryBus`, nor call `QueryService` or perform queries. Any aggregate state required for command processing must be retrieved inside the **use case** via its domain repository, or provided in the command payload.
- **QueryService / Read Path Cannot Mutate**: `QueryService` and read HTTP adapters MUST NOT inject, invoke, or dispatch via `CommandBus`, nor call `CommandService`. They are strictly read-only and side-effect free.
- **No Cross-Calling**: Command and Query services/adapters must never inject or call one another.
- **Controller & Adapter Boundaries**:
  - Public BFF Controllers MUST NOT inject `CommandBus`, `QueryBus`, handlers, use cases, outbound ports, or HTTP clients directly—they delegate to `Seller*CommandService` / `Seller*QueryService` and assemblers.
  - Domain service `*HttpAdapter` classes MUST reside strictly under `..internal.adapter.inbound.http..` and MUST NOT inject repositories, persistence adapters, or use cases directly—they dispatch through `{group}CommandBus` / `{group}QueryBus`.
- **Query Handlers Read via Query Ports**: Query use cases and `QueryHandler` classes MUST NOT inject domain write `*Repository` ports or load full aggregates. Reads go through `*QueryPort` returning view records.
