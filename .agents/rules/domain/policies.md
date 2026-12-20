# R14. Policies

Load when encoding a business rule or deciding where a rule belongs.

Business rules live in **value objects**, **aggregates**, **domain services**, and **policies** — never in controllers, BFF services, HTTP adapters, mappers, CQRS handlers, or use case services.

## Ownership Decision Order

1. **Value Object invariant**: self-validating rule for an immutable concept without identity (`domain/value-objects.md`).
2. **Aggregate invariant**: protects state consistency within a single aggregate root (`domain/aggregates.md`).
3. **Domain Policy**: reusable, stateless decision/eligibility rule operating purely on domain types (this file).
4. **Domain Service**: stateless algorithmic/multi-aggregate operation that does not fit a single aggregate or policy (`domain/domain-services.md`).
5. **Application Policy**: decision rule that requires actor, session, security scope, or orchestration context against already-loaded data (this file).
6. **Use Case Service**: orchestrates ports, policies, and aggregate mutations without owning business rules.

## Domain policies

Path: `{name}-domain/.../policy/`

- Framework-agnostic, **stateless** pure domain decision rules: authorization of domain actions, placement, registration eligibility, delegation, approval criteria, and similar.
- Operate exclusively on domain types (aggregates, value objects, ids/codes).
- No Spring, no HTTP, no DTOs, no repositories, no outbound ports, no mutable state.
- Return domain results, booleans, or throw `{Bc}DomainError`-backed domain exceptions.
- Examples: `RoleDelegationPolicy`, `AccessPlacementPolicy`, `MerchantApprovalPolicy`, `ProductPublicationPolicy`.

## Application policies

Path: `service/{group}/{group}-service/src/main/java/com/grab/service/{group}/{module}/internal/policy/` (or `{name}-application/.../policy/` for pure framework-free application policies).

- Application/use-case rules that need application context: security scope, actor/session context, or cross-cutting access checks against already-loaded aggregates/views.
- May use Spring (`@Component`) when placed inside `service/{group}/{group}-service/.../internal/policy/`, and may use application-layer types.
- Policies placed in `{name}-application/.../policy/` MUST remain Spring-free (per `ApplicationArchRules`).
- MUST NOT inject repositories, query ports, or HTTP clients. Receive all needed inputs from the calling use case or handler.
- Examples: `InventoryLocationAccessPolicy`, `MerchantApprovalAccessPolicy`.

## Usage

- Use case services (or handlers in engine services like `workflow-service`) invoke policies, then apply aggregate mutations and persist via `{Domain}Repository`.
- Prefer domain policies when the rule is intrinsic to the bounded context.
- Use application policies only when the rule depends on app, security, or orchestration context.

## MUST NOT

- Inject `{Domain}Repository`, `*QueryPort`, `JpaRepository`, or outbound HTTP clients into any policy.
- Place business rules inside CQRS handlers, use case services, controllers, HTTP adapters, or mappers.
- Hold mutable state inside a policy.
