# R19. Naming

Load when naming a new type, package, or test method.

| Artifact | Pattern | Location |
|---|---|---|
| BFF Controller | `Seller{Entity}Controller` | `service/seller-bff/.../internal/adapter/inbound/rest/controller/` |
| BFF Command/Query Service | `Seller{Entity}CommandService` / `Seller{Entity}QueryService` | `service/seller-bff/.../internal/adapter/inbound/rest/service/` |
| BFF Request DTO | `{Action}{Entity}Request` | `service/seller-bff/.../internal/adapter/inbound/rest/dto/request/` |
| BFF Response DTO | `{Entity}Response` / `{Action}{Entity}Response` | `service/seller-bff/.../internal/adapter/inbound/rest/dto/response/` |
| BFF REST Mapper | `{Action}Seller{Entity}Mapper` | `service/seller-bff/.../internal/adapter/inbound/rest/mapper/` |
| BFF Model Assembler (entity) | `{Entity}ModelAssembler` | `service/seller-bff/.../internal/adapter/inbound/rest/assembler/` |
| BFF Model Assembler (per-operation) | `{Action}{Entity}ModelAssembler` | `service/seller-bff/.../internal/adapter/inbound/rest/assembler/` |
| BFF API Root / Context Root | `SellerApiRootController` / `Seller{Context}RootController` | `service/seller-bff/.../internal/adapter/inbound/rest/hateoas/` |
| BFF HATEOAS Link Facade | `Seller{Scope}ApiLinks` | `service/seller-bff/.../internal/adapter/inbound/rest/hateoas/` |
| BFF Outbound Port | `Seller{Capability}OutboundPort` | `service/seller-bff/.../port/outbound/` |
| BFF Outbound Port DTO | Nested `record` inside `*OutboundPort` | inside `service/seller-bff/.../port/outbound/{Port}.java` |
| BFF Outbound HTTP Client | `{Client}HttpClientAdapter` | `service/seller-bff/.../internal/adapter/outbound/http/` |
| BFF Outbound HTTP Client Mapper | `{Client}HttpClientMapper` | `service/seller-bff/.../internal/adapter/outbound/http/mapper/` |
| WebClient Error Executor | `WebClientExecutor` / `{Group}WebClientExecutor` | `.../internal/adapter/outbound/http/` |
| Service HTTP Contract Request | `{Action}{Entity}HttpRequest` | `service/{group}/{group}-http-contract/.../http/{group}/{domain}/` |
| Service HTTP Contract Response | `{Entity}HttpResponse` | `service/{group}/{group}-http-contract/.../http/{group}/{domain}/` |
| Service Event Contract | `{EventName}IntegrationEvent` | `service/{group}/{group}-event-contract/.../event/{group}/{domain}/` |
| Service Inbound HTTP Adapter | `{Capability}HttpAdapter` | `service/{group}/{group}-service/.../{domain}/internal/adapter/inbound/http/` |
| Service Inbound HTTP Mapper | `{Action}HttpMapper` | `service/{group}/{group}-service/.../{domain}/internal/adapter/inbound/http/mapper/` |
| Service Outbound HTTP Adapter | `{TargetCapability}HttpAdapter` | `service/{group}/{group}-service/.../{domain}/internal/adapter/outbound/http/` |
| Command record | `{Action}{Entity}Command` | `{name}-application/.../model/write/` |
| Query record | `Get{Entity}Query` / `List{Entities}Query` | `{name}-application/.../model/read/` |
| Command/Query Handler | `{Action}{Entity}CommandHandler` / `{Action}{Entity}QueryHandler` | `service/{group}/{group}-service/.../{domain}/internal/command\|query/handler/` |
| Aggregate Root | `{Entity}` (extends `AggregateRoot<Id>`) | `{name}-domain/.../aggregate/` |
| Child Entity | `{ChildEntity}` (extends `Entity<Id>`) | `{name}-domain/.../aggregate/` or `.../entity/` |
| Value Object | `{Concept}` (immutable `record` or enum) | `{name}-domain/.../valueobject/` |
| Domain Event | `{Entity}{PastTenseVerb}Event` (`record` implementing `Event`) | `{name}-domain/.../event/` |
| Domain Service | `{Capability}Service` (stateless pure logic) | `{name}-domain/.../service/` |
| Domain Specification | `{Rule}Spec` (implements `framework.specification.Specification<T>`) | `{name}-domain/.../specification/` |
| Domain Error | `{Bc}DomainError` (`sealed interface` with `record` subtypes) | `{name}-domain/.../exception/` |
| Domain Policy | `{Capability}Policy` | `{name}-domain/.../policy/` |
| Application Policy | `{Capability}Policy` | `service/{group}/{group}-service/.../{domain}/internal/policy/` (or `{name}-application/.../policy/` if framework-free) |
| Inbound use case port | `{Action}{Entity}UseCase` | `{name}-application/.../port/inbound/` |
| Use case service | `{Action}{Entity}Service` | `{name}-application/.../service/` |
| Outbound Intra write port (Domain Repository) | `{Aggregate}Repository` (one per aggregate root) | `{name}-domain/.../port/outbound/` |
| Outbound Intra read port (Application Query) | `{Domain}QueryPort` | `{name}-application/.../port/outbound/` |
| Outbound Inter port (Application ACL Port) | `{TargetDomain}{Capability}Port` | `{name}-application/.../port/outbound/` |
| Persistence write adapter (Intra only) | `{Domain}RepositoryAdapter` | `{name}-adapter-persistence/.../adapter/` |
| Persistence query adapter (Intra only) | `{Domain}QueryAdapter` | `{name}-adapter-persistence/.../adapter/` |
| Persistence executor | `{Domain}PersistenceExecutor` | `{name}-adapter-persistence/.../adapter/` |
| Spring Data JPA | `{Domain}JpaRepository` | `{name}-adapter-persistence/.../repository/jpa/` |
| Query specification | `{Domain}*Specification` (or `{Domain}SearchCriteria`) | `{name}-adapter-persistence/.../specification/jpa/` |
| Read view | `{Domain}View` / `{Domain}Summary` | `{name}-application/.../model/read/` |
| Test method | `{functionName}_{input}_{expectedBehavior}` | `src/test/java/...` |
