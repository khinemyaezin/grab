# R4. Services & Inbound HTTP Adapters

Load when creating or changing BFF command/query services or domain service inbound HTTP adapters.

## Service Archetypes

1. **BFF Command & Query Services (`service/{bff}/.../adapter/inbound/rest/service/`)**:
   - Named `Seller{Entity}CommandService` (writes) and `Seller{Entity}QueryService` (reads).
   - Inject `@Qualifier("sellerCommandBus")` or `@Qualifier("sellerQueryBus")` and single-operation REST mappers.
   - Map incoming REST requests via `mapper.toCommand(...)` / `mapper.toQuery(...)`, dispatch on the scoped bus, and return `mapper.toResponse(...)`.
   - No direct database, repository, or downstream `WebClient` access.
2. **Domain Service Inbound HTTP Adapters (`service/{group}/{group}-service/.../internal/adapter/inbound/http/`)**:
   - Thin `@RestController` boundary at `/internal/v1/...` implementing the service's HTTP contract endpoints.
   - Inject group-scoped `@Qualifier("{group}CommandBus")` or `@Qualifier("{group}QueryBus")` and dedicated single-operation MapStruct mappers (`*HttpMapper`).
   - Map `*HttpRequest` via `mapper.toCommand(...)` / `mapper.toQuery(...)`, dispatch via the scoped bus, and return `mapper.toResponse(...)`.

## MUST

- `@Service` (BFF services) or `@RestController` (internal HTTP adapters).
- Maintain strict CQRS separation between Command path (writes) and Query path (reads).
- Write path: inject only the service-scoped `CommandBus`, operation-specific mappers (`toCommand`), and identity utilities (`IdGenerator`) if needed.
- Read path: inject only the service-scoped `QueryBus` and query mappers (`toQuery`).

## MUST NOT

- Cross-call between Command and Query pipelines:
  - Write services / adapters MUST NOT inject, call, or dispatch via `QueryBus` or any query service.
  - Write services / adapters MUST NOT perform queries. If business logic needs aggregate data, the command handler/use case must load the aggregate via its domain repository port, or required inputs must be provided in the request payload.
  - Read services / adapters MUST NOT inject, call, or dispatch via `CommandBus` or any command service.
  - Read services / adapters MUST NOT trigger state changes or side effects.
- Inject or call persistence repositories, JPA repositories, or persistence adapters. Only handlers and use cases touch persistence ports.
- Contain domain business rules. Those belong in domain aggregates or domain/application policies.
