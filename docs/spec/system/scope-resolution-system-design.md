# System Design: OAuth2 Resource Server Propagation & Manifest-Driven Scope Resolution

> **Classification:** Platform Authorization Infrastructure & Cross-Service Scope Architecture
> **Supporting Modules:** `framework`, `authorization-infrastructure`, `outbox-infrastructure`, `outbox-redpanda-adapter`, `redpanda-adapter`, `service/authorization-server`, `service/seller-bff`, `service/{group}/{group}-service`
> **Related Specs:** [API Security Tech Spec](api-security-tech-spec.md), [Security Manifest Consistency](security-manifest-consistency-tech-spec.md), [Logging & Tracing](logging-tracing-tech-spec.md)

---

## 1. Architectural Overview & Layer Diagram

Authentication and scope authorization are unified around **Spring Security (`SecurityContextHolder`)** and **shared `framework` contracts**, reusing native Spring Boot OAuth2 features instead of custom wrappers:

- **Synchronous HTTP**: `seller-bff` forwards the user's RS256 Bearer JWT using Spring's native `ServletOAuth2AuthorizedClientExchangeFilterFunction`. Domain services act as Spring OAuth2 Resource Servers verifying JWTs locally against cached JWKS keys (`spring.security.oauth2.resourceserver.jwt.*`) and converting claims into `ActorAuthenticationToken(AuthenticatedActor, bearerToken)` inside `SecurityContextHolder`.
- **Asynchronous Messaging (Outbox / Redpanda)**: Expiring JWTs are never persisted in outbox/Redpanda. Instead, `ActorSnapshotCodec` encodes `AuthenticatedActor` into `OutboxEventHeaders` -> `BrokerHeaders.ACTOR` (`X-Authenticated-Actor`), and `SecurityContextMessagingRunner` restores `ActorAuthenticationToken` into `SecurityContextHolder` (cleared in `finally`) before dispatching to `@EventListener`.
- **Inbound-Only Scope Enforcement**: Commands, Queries, and CQRS handlers stay 100% decoupled. `@RequireScope` (and `@PreAuthorize`) are placed only on inbound `*HttpAdapter` and `@EventListener` methods that require protection, evaluated by `ScopeValidationAspect` -> `ScopeAuthorizationEngine` using `framework`'s `ScopeHierarchyGraph` (root `"global"`, shared with `identity-domain`) and read-only `ScopeTargetResolver` beans.

```mermaid
flowchart TB
    subgraph AuthServer ["IAM (service/authorization-server)"]
        JwtCust["AuthorizationJwtCustomizer (RS256 at+jwt)"]
        Jwks["JWKS Endpoint (/oauth2/jwks)"]
    end

    subgraph EdgeLayer ["Platform Edge (service/seller-bff)"]
        OidcSec["SecurityContextHolder + OAuth2AuthorizedClientManager"]
        BffCtrl["Public REST Controllers (/api/v1/...)"]
        BffClient["WebClient + ServletOAuth2AuthorizedClientExchangeFilterFunction"]
    end

    subgraph AuthzKit ["Platform Kit (authorization-infrastructure)"]
        JwtConv["JwtToActorAuthenticationConverter + ActorAuthenticationToken"]
        PeerProp["BearerTokenPropagationExchangeFilter (WebClient)"]
        Codec["ActorSnapshotCodec + SecurityContextMessagingRunner"]
        Aspect["ScopeValidationAspect (@RequireScope + SimpleEvaluationContext)"]
        Engine["ScopeAuthorizationEngine"]
        TargetPort["ScopeTargetResolver (Interface)"]
        ScopeErr["ScopeAuthorizationException (Sealed DomainException)"]
    end

    subgraph MessagingInfra ["Messaging Kits (outbox + redpanda)"]
        OutboxProd["JpaOutboxDomainEventProducer (actorHeaderSupplier)"]
        OutboxDisp["RedpandaOutboxEventDispatcher (BrokerHeaders.ACTOR)"]
        MsgIn["OutboxContextRedpandaMessageHandler"]
    end

    subgraph DomainService ["Headless Domain Service (e.g., merchandising-service)"]
        ResServer["Spring OAuth2 Resource Server (Local JWKS JwtDecoder)"]
        SecCtx["SecurityContextHolder (ActorAuthenticationToken)"]
        HttpAdapter["*HttpAdapter (@PreAuthorize + @RequireScope)"]
        EventListener["*EventListener (@PreAuthorize + @RequireScope)"]
        ServiceBus["Scoped CommandBus / QueryBus"]
        Handlers["CQRS Handlers (@ModuleTransactional)"]
        Resolvers["Concrete *ScopeTargetResolver (@Component)"]
        QueryPorts["Read-Only *QueryPort (ZoneQueryPort, LocationQueryPort)"]
        ExHandler["InternalHttpExceptionHandler (RFC 7807 ProblemDetail)"]
    end

    subgraph FrameworkLayer ["Shared Contracts (framework)"]
        ActorModel["AuthenticatedActor / AccessContext"]
        GraphModel["ScopeDeclaration / ScopeHierarchyGraph (root: global)"]
        ErrContract["DomainException / MessageSource / ErrorCategory"]
    end

    JwtCust --> OidcSec
    Jwks -.->|"Cached Public Keys"| ResServer
    OidcSec --> BffCtrl --> BffClient
    BffClient -->|"HTTP: Authorization Bearer JWT"| ResServer
    ResServer --> JwtConv --> SecCtx
    ResServer --> HttpAdapter

    Handlers --> OutboxProd --> OutboxDisp
    OutboxDisp -->|"Redpanda Header: X-Authenticated-Actor"| MsgIn
    MsgIn --> Codec --> SecCtx
    MsgIn --> EventListener

    Aspect -.->|"Intercepts @RequireScope"| HttpAdapter
    Aspect -.->|"Intercepts @RequireScope"| EventListener
    Aspect --> SecCtx
    Aspect --> Engine
    Engine --> GraphModel
    Engine --> TargetPort
    Engine --> ScopeErr
    ScopeErr --> ExHandler

    PeerProp --> SecCtx
    Resolvers -.->|"implements"| TargetPort
    Resolvers --> QueryPorts
    HttpAdapter --> ServiceBus
    EventListener --> ServiceBus
    ServiceBus --> Handlers

    JwtConv --> ActorModel
    ScopeErr --> ErrContract
```

### Layer Responsibility Matrix

| Layer | Module | Responsibility | Forbidden Dependencies |
| :--- | :--- | :--- | :--- |
| **Contracts** | `framework` | `AuthenticatedActor`, `AccessContext`, `ScopeDeclaration`, `ScopeHierarchyGraph` (root `"global"`, shared by `identity-domain` & `authorization-infrastructure`), `BrokerHeaders`, `OutboxEventHeaders`, `DomainException` | Spring, Servlet, JPA |
| **Authorization Kit** | `authorization-infrastructure` | `ActorAuthenticationToken`, `JwtToActorAuthenticationConverter`, `InternalResourceServerSecurityConfig`, `BearerTokenPropagationExchangeFilter`, `ActorSnapshotCodec`, `SecurityContextMessagingRunner`, `@RequireScope`, `ScopeTargetResolver`, `ScopeAuthorizationEngine`, `ScopeValidationAspect`, sealed `ScopeAuthorizationError` | Domain aggregates, JPA entities, concrete `*QueryPort`s |
| **Platform Edge** | `service/seller-bff` | OIDC login + Redis session; forwards Bearer JWT via Spring's native `ServletOAuth2AuthorizedClientExchangeFilterFunction` | Persistence adapters, hardcoded URL scope filters (once `SellerContextRequiredFilter` is retired) |
| **Messaging Kits** | `outbox-infrastructure`, `outbox-redpanda-adapter` | Stamps actor snapshot header via `Supplier<String>`, emits `BrokerHeaders.ACTOR` (zero changes to `redpanda-adapter`), runs consumer inside `SecurityContextMessagingRunner` | Direct Spring Security imports |
| **Domain Service** | `service/{group}/{group}-service` | Configures native `spring.security.oauth2.resourceserver.jwt.*`; builds `ScopeHierarchyGraph` from module `ScopeDeclaration`s; implements read-only `ScopeTargetResolver`s; annotates protected `*HttpAdapter` and `@EventListener` methods | Hardcoded scope `if/else` trees, `@RequireScope` / `SecurityContextHolder` in Commands, Queries, or Handlers |

---

## 2. Class Diagram: `ScopeAuthorizationEngine` & Scope Resolution

```mermaid
classDiagram
    class AuthenticatedActor {
        <<framework record>>
        +String platformUserId
        +String issuer
        +String subject
        +String email
        +Set~String~ roles
        +Set~String~ authorities
        +AccessContext accessContext
        +long authenticationVersion
    }

    class AccessContext {
        <<framework record>>
        +String assignmentId
        +String scopeKey
        +String scopeId
    }

    class ScopeHierarchyGraph {
        <<framework.security>>
        +String ROOT_SCOPE_KEY = "global"$
        -Map~String, Set~String~~ impliedByScope
        +ScopeHierarchyGraph fromDeclarations(Collection~ScopeDeclaration~ declarations)$
        +Set~String~ impliedScopeKeys(String actorScopeKey)
        +boolean implies(String actorScopeKey, String targetScopeKey)
        +boolean isRootScope(String actorScopeKey)
        +boolean isEffective(String scopeKey)
    }

    class ActorAuthenticationToken {
        -AuthenticatedActor actor
        -String bearerTokenValue
        +AuthenticatedActor getPrincipal()
        +Optional~String~ bearerToken()
        +Collection~GrantedAuthority~ getAuthorities()
    }

    class JwtToActorAuthenticationConverter {
        +ActorAuthenticationToken convert(Jwt jwt)
    }

    class RequireScope {
        <<annotation>>
        +String[] allowedScopes()
        +String scopeId()
        +String resourceType()
        +String resourceId()
    }

    class ScopeRequirement {
        <<record>>
        +Set~String~ allowedScopes
        +String scopeIdExpression
        +Optional~String~ resolvedScopeId
        +String resourceType
        +String resourceIdExpression
        +Optional~String~ resolvedResourceId
    }

    class ScopeBinding {
        <<record>>
        +String scopeKey
        +String scopeId
    }

    class ScopeTargetResolution {
        <<sealed interface>>
    }

    class Owned {
        <<record>>
        +List~ScopeBinding~ bindings
    }

    class NotFound {
        <<record>>
    }

    class Unresolvable {
        <<record>>
        +String reason
    }

    class ScopeTargetResolver {
        <<interface>>
        +String resourceType()
        +ScopeTargetResolution resolve(String resourceId)
    }

    class ScopeAuthorizationEngine {
        -ScopeHierarchyGraph hierarchyGraph
        -Map~String, ScopeTargetResolver~ resolversByType
        +void authorize(Optional~AuthenticatedActor~ actor, ScopeRequirement requirement)
    }

    class ScopeValidationAspect {
        -ScopeAuthorizationEngine authorizationEngine
        +void validateScope(JoinPoint joinPoint, RequireScope requireScope)
    }

    class ScopeAuthorizationError {
        <<sealed MessageSource>>
    }

    class ScopeAuthorizationException {
        <<DomainException>>
    }

    class ZoneScopeTargetResolver {
        -ZoneQueryPort zoneQueryPort
        -LocationQueryPort locationQueryPort
        +String resourceType()
        +ScopeTargetResolution resolve(String resourceId)
    }

    AuthenticatedActor --> AccessContext : accessContext
    ActorAuthenticationToken --> AuthenticatedActor : wraps principal
    JwtToActorAuthenticationConverter ..> ActorAuthenticationToken : creates from Jwt
    ScopeValidationAspect ..> RequireScope : intercepts
    ScopeValidationAspect --> ScopeAuthorizationEngine : passes actor + requirement
    ScopeValidationAspect ..> ScopeRequirement : builds via SimpleEvaluationContext
    ScopeAuthorizationEngine --> ScopeHierarchyGraph : computes impliedScopeKeys
    ScopeAuthorizationEngine --> ScopeTargetResolver : routes by resourceType
    ScopeAuthorizationEngine ..> ScopeAuthorizationException : throws on deny
    ScopeAuthorizationException --> ScopeAuthorizationError : wraps
    ScopeTargetResolver ..> ScopeTargetResolution : returns
    ScopeTargetResolution <|.. Owned : permits
    ScopeTargetResolution <|.. NotFound : permits
    ScopeTargetResolution <|.. Unresolvable : permits
    Owned --> ScopeBinding : bindings
    ScopeTargetResolver <|.. ZoneScopeTargetResolver : implements
```

---

## 3. Flowchart: `ScopeValidationAspect` & `ScopeAuthorizationEngine` Decision Flow

Every branch is **fail-closed**: missing authentication in `SecurityContextHolder`, missing `AccessContext`, unregistered scope key, missing `scopeId`, missing `ScopeTargetResolver`, empty ownership bindings, or `Unresolvable` all deny before the adapter/listener body runs.

```mermaid
flowchart TD
    Start(["Inbound Call Hits @RequireScope Method"])
    Extract["ScopeValidationAspect intercepts via @Before"]
    ReadCtx["Read Optional AuthenticatedActor from SecurityContextHolder"]
    EvalExpr["SimpleEvaluationContext.forReadOnlyDataBinding() resolves scopeId & resourceId"]
    CallEngine["Call ScopeAuthorizationEngine.authorize(actor, requirement)"]

    CheckActor{"Step 1: AuthenticatedActor present?"}
    DenyUnauth(["DENY: 401 UNAUTHORIZED (ActorMissing)"])

    CheckAccessCtx{"Step 2: AccessContext present with non-blank scopeKey and scopeId?"}
    DenyNoCtx(["DENY: 403 FORBIDDEN (ContextMissing)"])

    ComputeImplied["Step 3: implied = ScopeHierarchyGraph.impliedScopeKeys(actor.scopeKey)"]
    CheckEligible{"Any allowedScope in implied?"}
    DenyNotAllowed(["DENY: 403 FORBIDDEN (ScopeDenied)"])

    HasScopeId{"Step 4: @RequireScope.scopeId specified?"}
    IsRootForScopeId{"Actor holds root scope (global)?"}
    CheckScopeIdMatch{"resolvedScopeId non-blank AND equals actor.scopeId?"}
    DenyScopeId(["DENY: 403 FORBIDDEN (ScopeDenied)"])

    HasResource{"Step 5: @RequireScope.resourceType specified?"}
    CheckResId{"resolvedResourceId non-blank?"}
    LookupResolver{"ScopeTargetResolver registered for resourceType?"}
    InvokeResolver["resolution = resolver.resolve(resolvedResourceId)"]

    SwitchRes{"Evaluate ScopeTargetResolution"}
    IsRootForRes{"Actor holds root scope (global)?"}
    CheckBindings{"bindings non-empty AND contains (actor.scopeKey, actor.scopeId)?"}
    DenyNotOwned(["DENY: 403 FORBIDDEN (ScopeDenied)"])
    DenyUnresolvable(["DENY: 403 FORBIDDEN (ScopeDenied: unresolvable)"])

    AllowNotFound(["ALLOW: Proceed to Adapter (Domain returns canonical 404)"])
    Allow(["ALLOW: Proceed to Adapter Mapping & CommandBus / QueryBus"])

    Start --> Extract --> ReadCtx --> EvalExpr --> CallEngine --> CheckActor

    CheckActor -- No --> DenyUnauth
    CheckActor -- Yes --> CheckAccessCtx

    CheckAccessCtx -- No --> DenyNoCtx
    CheckAccessCtx -- Yes --> ComputeImplied --> CheckEligible

    CheckEligible -- No --> DenyNotAllowed
    CheckEligible -- Yes --> HasScopeId

    HasScopeId -- No --> HasResource
    HasScopeId -- Yes --> IsRootForScopeId
    IsRootForScopeId -- Yes --> HasResource
    IsRootForScopeId -- No --> CheckScopeIdMatch
    CheckScopeIdMatch -- No --> DenyScopeId
    CheckScopeIdMatch -- Yes --> HasResource

    HasResource -- No --> Allow
    HasResource -- Yes --> IsRootForRes
    IsRootForRes -- Yes --> Allow
    IsRootForRes -- No --> CheckResId
    CheckResId -- No --> DenyUnresolvable
    CheckResId -- Yes --> LookupResolver
    LookupResolver -- No --> DenyUnresolvable
    LookupResolver -- Yes --> InvokeResolver --> SwitchRes

    SwitchRes -- "Unresolvable(reason)" --> DenyUnresolvable
    SwitchRes -- "NotFound()" --> AllowNotFound
    SwitchRes -- "Owned(leaf, ancestors)" --> CheckBindings
    CheckBindings -- Yes --> Allow
    CheckBindings -- No --> DenyNotOwned
```

---

## 4. Key Component Notes

### 4.1 Manifest-Driven Scope Graph (`ScopeHierarchyGraph` in `framework`)

```mermaid
flowchart TD
    Root["global (root, ScopeKey.GLOBAL_VALUE)"]
    Acct["merchant.account (parent: global)"]
    Store["merchant.storefront (parent: merchant.account)"]
    Loc["inventory.fulfillment-location (parent: merchant.account)"]

    Root --> Acct
    Acct --> Store
    Acct --> Loc
```

- Single source of truth in `framework` shared by `identity-domain`'s `ScopeHierarchy` (delegates tree math) and `authorization-infrastructure`'s `ScopeAuthorizationEngine`.
- Precomputes $O(1)$ `impliedScopeKeys`: `"global"` -> all active scopes; `"merchant.account"` -> `{"merchant.account", "merchant.storefront", "inventory.fulfillment-location"}`; leaf scopes -> `{self}`; unregistered key -> `{}` (fail-closed).

### 4.2 Resource Ownership Chains (`ScopeTargetResolver`)

| Resource Type | Backing Read-Only `*QueryPort`s | Example Resolved `Owned(bindings)` |
| :--- | :--- | :--- |
| `inventory.location` | `LocationQueryPort` (`LocationView`) | `[("inventory.fulfillment-location", "loc-1"), ("merchant.account", "mer-9")]` |
| `inventory.zone` | `ZoneQueryPort` (`ZoneView`) + `LocationQueryPort` | `[("inventory.fulfillment-location", "loc-1"), ("merchant.account", "mer-9")]` |
| `inventory.bin` | `BinQueryPort` (`BinView`) + `ZoneQueryPort` + `LocationQueryPort` | `[("inventory.fulfillment-location", "loc-1"), ("merchant.account", "mer-9")]` |
| `inventory.item` | `InventoryQueryPort` | `[("merchant.account", "mer-9")]` |
| `catalog.product` | `ProductQueryPort` | `[("merchant.account", "mer-9")]` |
| `saleschannel.channel` | `SalesChannelQueryPort` | `[("merchant.account", "mer-9")]` |

### 4.3 Sealed Errors & Boundary Guard
- `ScopeAuthorizationError` (`ActorMissing` -> `401`, `ContextMissing` -> `403`, `ScopeDenied` -> `403`) + `ScopeAuthorizationException extends DomainException` serialize automatically via each service's `InternalHttpExceptionHandler` -> RFC 7807 `ProblemDetail` -> `WebClientExecutor` -> `GlobalApiExceptionHandler`.
- ArchUnit rule in `ServiceArchitectureTest` forbids `@RequireScope`, `@PreAuthorize`, and `SecurityContextHolder` inside `*-application`, `..command.handler..`, and `..query.handler..`.
