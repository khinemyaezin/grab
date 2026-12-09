# R3. Controllers & HTTP Boundaries

Load when creating or changing BFF REST controllers or internal service HTTP adapters.

## Boundary Separation

1. **Public Platform BFF Controllers (`service/{bff}/.../adapter/inbound/rest/controller/`)**:
   - Serve client-facing REST + HATEOAS APIs (currently `service/seller-bff` at `/api/v1/{resource}`).
   - Inject `Seller*CommandService`, `Seller*QueryService`, and `*ModelAssembler` (or entity/operation assemblers).
   - Return `ResponseEntity<EntityModel<T>>` (single), `ResponseEntity<PagedModel<EntityModel<T>>>` (paginated), or `ResponseEntity<Void>` plus `Location` header.
   - Use `@Valid @RequestBody`, `@AuthenticationPrincipal SellerSecurityPrincipal` (or actor/scope principal), and `@PreAuthorize(...)` where required.
   - **SSE Push-Edge Exception**: Dedicated authenticated Server-Sent Events stream controllers (e.g., `SellerEventStreamController` at `GET /api/v1/events/stream`) return `SseEmitter` (`text/event-stream`) and delegate directly to the BFF's local `SseHub` (never injecting `CommandBus`, `QueryBus`, or Kafka/Redpanda client types).
2. **Internal Domain Service HTTP Adapters (`service/{group}/{group}-service/.../adapter/inbound/http/*HttpAdapter`)**:
   - Headless domain services MUST NOT expose public BFF routes (`/api/...`) or HATEOAS representations (`EntityModel`, `PagedModel`).
   - `@RestController` inside domain services is permitted **strictly** in `..internal.adapter.inbound.http..` under `@RequestMapping("/internal/v1/...")`.
   - Accept and return `*-http-contract` `*HttpRequest` / `*HttpResponse` Java `record`s directly (`ResponseEntity<*HttpResponse>` or `ResponseEntity<List<*HttpResponse>>`).
   - Inject only group-scoped `@Qualifier("{group}CommandBus")` or `@Qualifier("{group}QueryBus")` and single-operation `*HttpMapper`s.

## MUST

- Constructor injection (or `@RequiredArgsConstructor` when no `@Qualifier` is needed on the bus).
- Delegate write operations (POST, PUT, PATCH, DELETE) strictly to `*CommandService` (in BFF) or `{group}CommandBus` (in internal HTTP adapters).
- Delegate read operations (GET) strictly to `*QueryService` (in BFF) or `{group}QueryBus` (in internal HTTP adapters).
- Keep write and read paths cleanly separated without mixing responsibilities.

## MUST NOT

- Create public REST controllers or HATEOAS assemblers inside domain service groups (`account`, `merchandising`, `channel`, `checkout`, `workflow`).
- Put `@RestController` or `org.springframework.web.bind.annotation..` classes outside `..internal.adapter.inbound.http..` in domain services or outside `..internal.adapter.inbound.rest..` in BFFs.
- Put business logic in controllers or `*HttpAdapter`s.
- Inject `CommandBus` or `QueryBus` directly in public BFF controllers (BFF controllers go through `Seller*CommandService` / `Seller*QueryService`).
- Inject or call CQRS handlers, use cases, persistence repositories, or persistence adapters from controllers or `*HttpAdapter`s.
- Call write methods / `CommandBus` from a GET endpoint, or read methods / `QueryBus` from a state-mutating endpoint.
