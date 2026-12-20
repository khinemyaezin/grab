# R10. Service Communication & HTTP Contract Protocols

Load when exposing internal service APIs, consuming another service synchronously, or implementing outbound HTTP adapters.

## 1. Internal HTTP Contract Protocol

Services communicate synchronously across process boundaries via **Internal HTTP Contracts** (`*-http-contract`) over Spring `WebClient`, replacing legacy in-process ports and Java RMI.

### Package & File Structure

| Component | Location | Example |
|---|---|---|
| Published HTTP Contract Records | `service/{group}/{group}-http-contract/src/main/java/com/grab/service/contract/http/{group}/{domain}/*HttpRequest.java`, `*HttpResponse.java` | `com.grab.service.contract.http.account.identity.RegisterSellerUserHttpRequest` |
| Service Inbound HTTP Adapter | `service/{group}/{group}-service/src/main/java/com/grab/service/{group}/{domain}/internal/adapter/inbound/http/{Capability}HttpAdapter.java` | `com.grab.service.account.identity.internal.adapter.inbound.http.SellerRegistrationHttpAdapter` |
| Single-Operation HTTP Mapper | `service/{group}/{group}-service/src/main/java/com/grab/service/{group}/{domain}/internal/adapter/inbound/http/mapper/{Action}HttpMapper.java` | `com.grab.service.account.identity.internal.adapter.inbound.http.mapper.RegisterSellerUserHttpMapper` |
| BFF Outbound Port Interface | `service/{bff}/src/main/java/com/grab/service/{bff}/port/outbound/{Capability}OutboundPort.java` | `com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort` |
| BFF Outbound HTTP Client Adapter | `service/{bff}/src/main/java/com/grab/service/{bff}/internal/adapter/outbound/http/{Client}HttpClientAdapter.java` | `com.grab.service.sellerbff.internal.adapter.outbound.http.MerchantHttpClientAdapter` |
| Domain Outbound Port (Application) | `{consumer}-application/.../port/outbound/{TargetCapability}Port.java` | `com.merchant.application.port.outbound.PrimaryMarketRegionPort` |
| Service Outbound HTTP Adapter | `service/{consumer}-service/.../{domain}/internal/adapter/outbound/http/{TargetCapability}HttpAdapter.java` | `com.grab.service.account.merchant.internal.adapter.outbound.http.PrimaryMarketRegionHttpAdapter` |

### Rules for Internal HTTP Contracts & Adapters

1. **Contract Modules (`*-http-contract`)**:
   - Contain ONLY immutable Java `record`s (`*HttpRequest`, `*HttpResponse`) under `com.grab.service.contract.http.{group}.{domain}`.
   - MUST NOT contain Spring Web MVC annotations, `WebClient` clients, adapters, handlers, repositories, or business logic.
2. **Inbound HTTP Adapter (`*HttpAdapter`)**:
   - Annotated with `@RestController` and `@RequestMapping("/internal/v1/...")`, strictly under `..internal.adapter.inbound.http..`.
   - Injects only group-scoped `@Qualifier("{group}CommandBus")` or `@Qualifier("{group}QueryBus")` and dedicated single-operation `*HttpMapper`s.
   - MUST NOT contain business rules, JPA repository calls, or direct use-case/SQL calls.
3. **Outbound HTTP Adapters (`*HttpClientAdapter` / `*HttpAdapter`)**:
   - Use service-configured `WebClient` + `*WebClientExecutor` (`call`, `callOptional`, `run`).
   - Translate HTTP 4xx `ProblemDetail` responses to `RemoteDomainException` and HTTP 5xx / transport failures to `DownstreamServiceException` (never swallow failures silently except expected 404 on `callOptional`).
   - In domain services, annotate outbound HTTP calls invoked within a transactional flow with `@{Module}Transactional(propagation = Propagation.NOT_SUPPORTED)` (or invoke outside DB transactions) so network I/O does not hold database connections open.

---

## 2. Intra-Service vs. Inter-Service Boundaries

- **Persistence is strictly INTRA-module**: `{name}-adapter-persistence` communicates only with its own bounded-context database schema via JPA. It MUST NOT contain cross-service HTTP clients or cross-module adapters.
- **Cross-service synchronous calls** always go through an application outbound port (`{name}-application/.../port/outbound/*Port` or BFF `port/outbound/*OutboundPort`) implemented by an outbound HTTP adapter in the consuming `*-service` or BFF.
- **Cross-module synchronous calls within the same service** (if needed) use published service/application ports or group CQRS buses—never importing another bounded context's `internal/` classes or JPA repositories.

---

## MUST

- Keep all HTTP DTOs in `*-http-contract` as immutable Java `record`s.
- Keep `WebClient` base URLs and timeouts externalized in `grab.http.clients.*` properties.
- Route all cross-service synchronous calls through `*WebClientExecutor` for consistent `ProblemDetail` -> `RemoteDomainException` / `DownstreamServiceException` error translation and trace header propagation (`X-Trace-Id`).

## MUST NOT

- Inject outbound persistence repositories or JPA repositories into inbound or outbound HTTP adapters.
- Put business logic inside HTTP adapters or HTTP client mappers.
- Call another service's `/internal/v1/...` endpoints directly from controllers, domain aggregates, policies, or `*-adapter-persistence`.
- Allow cross-module imports into another context's `internal/` packages.
