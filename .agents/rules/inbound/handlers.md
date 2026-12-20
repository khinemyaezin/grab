# R7. Handlers

Load when creating or changing command/query handlers, or deciding who may use ports and repositories.

## MUST

### Domain Service CQRS Handlers (`service/{group}/{group}-service/.../{domain}/internal/command|query/handler/`)
- CommandHandler: `@Component` + `@RequiredArgsConstructor`, implements `CommandHandler<C,R>`. Use `@{Module}Transactional` for writes (e.g. `@IdentityTransactional`, `@CatalogTransactional`, `@CartTransactional`, `@WorkflowTransactional`).
- QueryHandler: `@Component` + `@RequiredArgsConstructor`, implements `QueryHandler<Q,R>`. Use `@{Module}ReadTransactional` for reads.
- Register with the service-scoped CQRS bus (`@Qualifier("{group}CommandBus")` / `@Qualifier("{group}QueryBus")`).
- Implement both `handle(...)` and `getCommandType()` / `getQueryType()`.
- Act as CQRS adapters: demarcate the module transaction boundary, adapt Command/Query records, and delegate execution to the appropriate inbound `*UseCase.execute(...)` port (or orchestrate application ports in engine services like `workflow-service`).
- Command use cases (or handlers in engine services) inject domain write port `{Aggregate}Repository` (one per aggregate root).
- Query use cases/handlers inject application query port `{Domain}QueryPort` (never `{Aggregate}Repository`). See `outbound/persistence.md`.
- Cascade work by dispatching another command/query via the service's scoped `CommandBus` / `QueryBus` (typically from an event listener), or by calling policies and ports within the use case orchestration.

### BFF CQRS Handlers (`service/{bff}/.../internal/command|query/handler/`)
- `@Component`, implements `CommandHandler<C,R>` or `QueryHandler<Q,R>`, registered with `sellerCommandBus` / `sellerQueryBus`.
- Delegate strictly to BFF outbound ports (`port/outbound/*OutboundPort`) implemented by HTTP client adapters.
- Never use `@Transactional` or inject persistence repositories.

## MUST NOT

- Embed business rules inline in the handler or use case service. Business rules belong in value objects, aggregates, domain services, and policies (R13–R14).
- Call another handler directly.
- Register handlers with a CQRS bus belonging to a different service group.
- Inject Spring Data `*JpaRepository` or concrete `*Adapter` classes directly. Handlers/use cases inject port interfaces only.
- Let controllers, services, mappers, assemblers, or policies inject or call ports, repositories, or adapters.
- Let event listeners call handlers or repositories directly. Listeners cascade via the destination service's scoped `CommandBus`/`QueryBus`.
