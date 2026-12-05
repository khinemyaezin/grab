# R14. Policies

Load when encoding a business rule or deciding where a rule belongs.

Business rules are controlled by policies, not by handlers, services, HTTP adapters, or controllers.

## Domain policies

Path: `{name}-domain/.../policy/`

- Framework-agnostic pure domain decision rules: authorization of domain actions, placement, registration eligibility, delegation, approval criteria, and similar.
- Operate on domain types (aggregates, value objects, ids/codes).
- No Spring, no HTTP, no DTOs, no repositories.
- Examples: `RoleDelegationPolicy`, `AccessPlacementPolicy`, `MerchantApprovalPolicy`.

## Application policies

Path: `service/{group}/{group}-service/src/main/java/com/grab/service/{group}/{module}/internal/policy/` (or `{name}-application/.../policy/`)

- Application/use-case rules that need application context: security scope, actor/session context, cross-cutting access checks against already-loaded aggregates.
- May use Spring (`@Component`) and application-layer types.
- MUST NOT inject repositories or HTTP clients. Receive needed data from the calling handler/use case or other already-resolved inputs.
- Examples: `InventoryLocationAccessPolicy`, `MerchantApprovalAccessPolicy`.

## Usage

- Handlers or use cases invoke policies, then apply aggregate mutations / persistence.
- Prefer domain policies when the rule is intrinsic to the bounded context.
- Use application policies when the rule depends on app, security, or orchestration context.
