# R13d. Domain Repositories, Bounded Contexts & Anti-Corruption Layer

Load when designing outbound ports, referencing another bounded context, adding a module dependency, or translating foreign contracts into a bounded context.

## Domain Write Repositories (`{bc}-domain/.../port/outbound/`)

A domain repository represents an in-memory-style collection of **aggregate roots** for a single bounded context.

### MUST

- Define **at most one write repository per aggregate root** (e.g. `ProductRepository`, `CategoryRepository`).
- Speak ubiquitous domain language: accept/return the aggregate root, `Id`, value objects, `Optional<Aggregate>`, `boolean`, or domain-specific collections.
- Keep interfaces completely framework-agnostic (zero Spring, JPA, `Pageable`, `Page`, `Sort`, or persistence DTO imports).
- Use `Id` from `com.grab.framework.id.Id` for aggregate identity parameters (not raw `String`).

### MUST NOT

- Create repositories for child entities that live inside an aggregate root's boundary (load and save them through the aggregate root).
- Add list/search/pagination read projections to `{Domain}Repository` — put reads in `{bc}-application/.../port/outbound/{Domain}QueryPort` returning `*View` records.
- Place foreign read-model/projection ports (e.g. data replicated from another bounded context) inside `{bc}-domain/.../port/outbound/` as `*Repository`; model them as explicit application ACL ports (`{bc}-application/.../port/outbound/{TargetDomain}{Capability}Port`) or local read-model ports using domain types.
- Depend on `{Domain}Repository` from domain policies, domain services, aggregates, or query handlers.

## Bounded Context Isolation & Strategic DDD

| Service Group | Bounded Contexts | Integration Style |
|---|---|---|
| `account` | `identity`, `merchant`, `customer` | Internal HTTP contracts (`account-http-contract`) + Integration events (`account-event-contract`) |
| `marchendising` (`merchandising`) | `catalog`, `inventory`, `pricing` | Internal HTTP contracts (`merchandising-http-contract`) + Integration events (`merchandising-event-contract`) |
| `channel` | `saleschannel`, `region`, `discovery` | Internal HTTP contracts (`channel-http-contract`) + Integration events (`channel-event-contract`) |
| `checkout` | `cart` (future `order`, `payment`) | Internal HTTP contracts (`checkout-http-contract`) + Integration events (`checkout-event-contract`) |
| `workflow` | saga workflow engine | Coordinates cross-context flows via `workflow-http-contract` + `workflow-event-contract` |

### Rules

- **No Direct Cross-Context Domain/Application Dependencies**: `{bc1}-domain` MUST NOT depend on `{bc2}-domain` or `{bc2}-application`. `{bc1}-application` MUST NOT depend on `{bc2}-domain` or `{bc2}-application`.
- **Context Translation via Anti-Corruption Layer (ACL)**:
  - Each consuming bounded context defines its own outbound port (`{bc}-application/.../port/outbound/{TargetDomain}{Capability}Port`) expressed in the **consumer's** ubiquitous language and domain types.
  - The outbound adapter in `service/{group}/{group}-service/.../{domain}/internal/adapter/outbound/http/` (or event listener in `inbound/event/`) acts as the **ACL**: it translates foreign `*-http-contract` or `*-event-contract` DTOs/enums/codes into the consumer's own domain value objects/models (and translates downstream errors).
  - Foreign `*-http-contract` or `*-event-contract` types MUST NOT leak into `{bc}-domain` (and should be translated at the ACL adapter before entering `{bc}-application` use cases).
- **Ubiquitous Language Consistency**: Each bounded context owns the meaning of its terms. When two contexts share a word (e.g. "Product" in `catalog` vs. `discovery` vs. `cart`), model them separately inside each context rather than sharing a monolithic domain model.
- **No Shared Kernel Drift**: Only technical primitives (`framework` `Id`, `AggregateRoot`, `Entity`, `Event`, `Specification`, `MessageSource`) are shared across bounded contexts. Never introduce a shared business domain JAR across contexts.
