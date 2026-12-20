# R22b. Architecture Conformance Testing with ArchUnit

Load when adding, updating, or troubleshooting ArchUnit tests across any module or standalone service.

> **Single Source of Truth**: Do NOT duplicate ArchUnit rule logic in docs or individual modules. The executable rules live exclusively in `grab/archunit-rules/src/main/java/com/grab/archunit/`.

## Preset Mapping (`grab/archunit-rules`)

Add `<artifactId>archunit-rules</artifactId>` (scope `test` inherited from root `pom.xml`) and invoke the matching preset:

| Layer / Module | Preset | Key Enforced Invariants |
|---|---|---|
| `{bc}-domain` | `DomainArchRules.checkAll("com.{bc}.domain")` | No Spring/JPA/Hibernate/Jackson/MapStruct/SLF4J/Lombok logging/Kafka/AWS/outer layers; policies & domain services free of outbound ports; events are `record`s; `*DomainError` is sealed with `record` subtypes; aggregates hold no port/repository fields. |
| `{bc}-application` | `ApplicationArchRules.checkAll("com.{bc}.application")` | No outer/infra/web/JPA/Kafka/AWS deps; no class-level `@Transactional`/`@RequireScope`/`@PreAuthorize`; `*Command`/`*Query`/`*Result`/`*View` are `record`s; services free of `*Adapter`/`*JpaRepository`. *(Note: also call `noTransactionalOrSecurityMethodAnnotations()` explicitly until wired into `checkAll`.)* |
| `{bc}-adapter-persistence` | `PersistenceArchRules.checkAll("com.{bc}.adapter.persistence")` | No `@Query(nativeQuery = true)`; no web/Kafka/service deps; `@Entity` restricted to `..entity..`, `..outbox..`, `..inbox..`; `*QueryAdapter` free of domain aggregates; no H2. |
| `*-http-contract` / `*-event-contract` | `ContractArchRules.checkAll("com.grab.service.contract.{http\|event}.{group}")` | API-only immutable `record`s; no web/JPA/adapters/handlers/business logic. |
| `*-service` | `DomainServiceArchRules` | No adapters/port impls in `internal.config`; cross-context `internal/` isolation; web annotations only in `..internal.adapter.inbound.http..`; no HATEOAS or removed monolith imports; Kafka/Redpanda confined to shared runtime config; `@Transactional` banned on boundary types; scoped bus qualifiers; query handlers free of `*Repository`; HTTP mappers free of repos/buses/services; scheduled jobs classified. |
| `seller-bff` | `BffArchRules` | `CommandService`/`QueryService` isolation; `@Transactional` ban; DTO `record` checks; no domain/persistence leaks. |
| Platform kits | `PlatformKitArchRules` | `checkCorePurity` (`framework`, `security-core`) and `checkAdapterDecoupling` (`logger-slf4j`, `storage-adapter-s3`, `scheduling-infrastructure`, `manifest-adapter-persistence`, `security-adapter`, `workflow-infrastructure`). |

## Minimal Test Template

```java
class {Module}ArchitectureTest {
    @Test
    void conformsToArchitectureRules() {
        DomainArchRules.checkAll("com.{bc}.domain");
    }
}
```

Test locations:
- Domain/application/persistence modules: `src/test/java/.../{Module}ArchitectureTest.java`
- Domain services: `service/{group}/{group}-service/src/test/java/com/grab/service/{group}/ServiceArchitectureTest.java`
- BFF / IAM: `service/seller-bff/src/test/java/.../SellerBffArchitectureTest.java`, `service/authorization-server/src/test/java/.../AuthorizationServerArchitectureTest.java`

## Verification Commands

Run targeted tests without triggering the full reactor or Docker containers:

```bash
./mvnw test -pl catalog-domain -Dtest=CatalogDomainArchitectureTest
./mvnw test -pl service/marchendising/merchandising-service -Dtest=ServiceArchitectureTest
./mvnw test -pl archunit-rules
```

## Legacy Violations

Freeze pre-existing violations outside the current task scope using `FreezingArchRule`, then set `freeze.store.default.allowStoreCreation=false` and `freeze.store.default.allowStoreUpdate=false` in `src/test/resources/archunit.properties` so no new violations can enter.

## Planned DDD ArchUnit Additions (Not Yet Enforced)

When adding these to `grab/archunit-rules`, freeze pre-existing violations first:
- Aggregate roots in `..domain.aggregate..` extend `AggregateRoot`, expose no public `set*` methods, and hold no direct fields referencing other `AggregateRoot` types (ID-only references).
- Value objects in `..domain.valueobject..` are immutable (`record` or all-`final` fields) and never extend `Entity` or `AggregateRoot`.
- Domain services in `..domain.service..` are stateless (no mutable non-final instance fields).
- Domain events in `..domain.event..` implement `com.grab.framework.domain.Event`.
- Bounded-context isolation: `com.{bc1}.domain..` / `com.{bc1}.application..` must not depend on `com.{bc2}.domain..` / `com.{bc2}.application..`.
- Domain repositories in `..domain.port.outbound..` do not reference Spring Data `Pageable`, `Page`, or `Sort`.
