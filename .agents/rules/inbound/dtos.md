# R8. DTOs & Contract Types

Load when creating or changing request/response DTOs, HTTP contract records, or outbound port message records.

## DTO Taxonomy

1. **Platform BFF REST DTOs (`service/{bff}/.../adapter/inbound/rest/dto/`)**:
   - Location: `dto/request/` and `dto/response/`.
   - Purpose: Client-facing payloads tailored to specific personas (e.g. Seller Central).
   - Validation: Request DTOs use Jakarta Bean Validation (`@NotBlank`, `@Min`, `@NotNull`, `@Pattern`, `@Size`).
   - Types: Primitives and `String` only on response DTOs.
2. **Service HTTP Contracts (`service/{group}/{group}-http-contract/`)**:
   - Location: `com.grab.service.contract.http.{group}.{submodule}/*HttpRequest.java` and `*HttpResponse.java`.
   - Purpose: Standalone immutable Java `record`s shared between HTTP service providers and consumers (`seller-bff`, `authorization-server`, and peer domain services).
   - Must have zero Spring Web, JPA, or business dependencies (API-only).
3. **BFF Outbound Port Records (`service/{bff}/.../port/outbound/`)**:
   - Location: Declared inside the outbound port interface (`*OutboundPort.java`) as nested immutable Java `record`s (e.g. `CreateProductRecord`, `ProductOutboundResult`).
4. **Application CQRS Records (`{bc}-application/model/`)**:
   - Commands: `model/write/{Action}{Entity}Command.java` implementing `Command<R>`.
   - Queries: `model/read/{QueryName}Query.java` implementing `Query<R>`.
   - Results: `model/write/*Result.java` or `model/read/*Result.java`.

## MUST

- All DTOs, HTTP contracts, outbound port records, commands, queries, and results MUST be immutable Java `record` types.
- Request DTOs in Platform BFFs use Jakarta Bean Validation annotations.
- Response DTOs and HTTP contracts use primitives and `String` (plus standard JDK types like `Instant`, `BigDecimal`, `List`, `Map`); `{bc}-application` records use primitives, `String`, and framework `Id`.
- Defensive copies for collections inside records when mutable inputs are passed: `items = items == null ? List.of() : List.copyOf(items)`.

## MUST NOT

- Put domain aggregate entities or JPA entities on response DTOs, HTTP contracts, or outbound port records.
- Accept or return domain aggregates or JPA entities from controllers, internal HTTP adapters, or outbound ports.
- Put Spring MVC, Jackson-heavy custom serializers, or business logic inside `*-http-contract` modules.
