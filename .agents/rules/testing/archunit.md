# R22b. Architecture Conformance Testing with ArchUnit

Load when setting up, extending, or maintaining architectural conformance tests across any module or standalone service.

## Core Principle

Architectural invariants defined in `AGENTS.md` and `.agents/rules/` MUST NOT rely solely on manual code reviews. They MUST be codified and enforced as fast, automated static tests using **ArchUnit** (`archunit-junit5`) during every `mvn test` execution.

---

## Required ArchUnit Invariant Rules

### 1. Pure Domain Isolation (R1, R13)
The domain layer (`..domain..`) MUST be framework-agnostic. It must have zero dependencies on Spring, JPA/Hibernate, Jackson, or outer layers (`application`, `adapter.persistence`, `service`).

```java
@ArchTest
static final ArchRule domain_layer_should_not_depend_on_frameworks =
    noClasses()
        .that().resideInAPackage("..domain..")
        .should().dependOnClassesThat()
        .resideInAnyPackage(
            "org.springframework..",
            "jakarta.persistence..",
            "com.fasterxml.jackson..",
            "..application..",
            "..adapter..",
            "com.grab.service.."
        );
```

### 2. Hexagonal Dependency Direction (R1, R2)
Inner layers must never depend on outer layers:
- `domain` is depended on by `application`, `adapter-persistence`, and `service`.
- `application` depends only on `domain` (and `framework`), never on `adapter-persistence` or `com.grab.service..`.

```java
@ArchTest
static final ArchRule application_layer_should_not_depend_on_outer_layers =
    noClasses()
        .that().resideInAPackage("..application..")
        .should().dependOnClassesThat()
        .resideInAnyPackage("..adapter.persistence..", "com.grab.service..");
```

### 3. Headless Domain Service & HTTP Adapter Isolation (R1, R3, R9)
In domain services (`account`, `merchandising`, `channel`, `checkout`, `workflow`), Spring Web MVC annotations (`org.springframework.web.bind.annotation..`) MUST reside strictly inside `..internal.adapter.inbound.http..`, and domain services MUST NOT depend on HATEOAS (`org.springframework.hateoas..`) or legacy `com.grab.app..` / `com.grab.store..` packages.

Published contract modules (`*-http-contract` and `*-event-contract` under `com.grab.service.contract..`) MUST remain API-only and MUST NOT depend on Spring Web MVC, JPA/persistence, adapters, handlers, or repositories.

```java
@ArchTest
static final ArchRule web_annotations_only_in_inbound_http_adapters =
    noClasses()
        .that().resideOutsideOfPackage("..internal.adapter.inbound.http..")
        .should().dependOnClassesThat()
        .resideInAPackage("org.springframework.web.bind.annotation..");

@ArchTest
static final ArchRule service_must_not_depend_on_removed_monolith =
    noClasses()
        .should().dependOnClassesThat()
        .resideInAnyPackage("com.grab.app..", "com.grab.store..");
```

### 4. Strict CQRS Separation & Scoped Bus Isolation (R2, R4, R25)
- `CommandService` classes and write adapters MUST NOT depend on `QueryBus`, `QueryService`, or `*QueryPort`.
- `QueryService` classes and read adapters MUST NOT depend on `CommandBus`, `CommandService`, or domain write `*Repository`.
- Inbound HTTP adapters and CQRS services MUST inject only their own service's `@Qualifier("{group}CommandBus")` / `@Qualifier("{group}QueryBus")`.

```java
@ArchTest
static final ArchRule command_service_must_not_access_query_bus_or_query_service =
    noClasses()
        .that().haveSimpleNameEndingWith("CommandService")
        .should().dependOnClassesThat()
        .haveSimpleNameEndingWith("QueryService")
        .orShould().dependOnClassesThat()
        .haveSimpleNameEndingWith("QueryBus");

@ArchTest
static final ArchRule query_service_must_not_access_command_bus_or_command_service =
    noClasses()
        .that().haveSimpleNameEndingWith("QueryService")
        .should().dependOnClassesThat()
        .haveSimpleNameEndingWith("CommandService")
        .orShould().dependOnClassesThat()
        .haveSimpleNameEndingWith("CommandBus");
```

### 5. Controller & Inbound HTTP Adapter Boundary Constraints (R3)
- BFF controllers (`..internal.adapter.inbound.rest.controller..`) MUST delegate to `Seller*CommandService` / `Seller*QueryService` and `*ModelAssembler`. They MUST NOT inject `CommandBus`, `QueryBus`, CQRS Handlers, Use Cases, Repositories, or Persistence Adapters.
- Domain service `*HttpAdapter` classes (`..internal.adapter.inbound.http..`) MUST NOT inject Repositories, `CommandHandler`, `QueryHandler`, or `UseCase` directly.

```java
@ArchTest
static final ArchRule controllers_must_not_inject_repositories_or_handlers =
    noClasses()
        .that().areAnnotatedWith(org.springframework.web.bind.annotation.RestController.class)
        .should().dependOnClassesThat()
        .haveSimpleNameEndingWith("Repository")
        .orShould().dependOnClassesThat()
        .haveSimpleNameEndingWith("CommandHandler")
        .orShould().dependOnClassesThat()
        .haveSimpleNameEndingWith("QueryHandler")
        .orShould().dependOnClassesThat()
        .haveSimpleNameEndingWith("UseCase");
```

### 6. No Native Queries in JPA Repositories (R11, Checklist #20)
Spring Data JPA repository methods MUST NOT use `@Query(nativeQuery = true)`.

```java
@ArchTest
static final ArchRule no_native_queries_in_jpa_repositories =
    methods()
        .that().areAnnotatedWith(org.springframework.data.jpa.repository.Query.class)
        .should(new ArchCondition<JavaMethod>("not have nativeQuery set to true") {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                Query queryAnnotation = method.getAnnotationOfType(Query.class);
                if (queryAnnotation != null && queryAnnotation.nativeQuery()) {
                    events.add(SimpleConditionEvent.violated(
                        method,
                        "Method " + method.getFullName() + " uses nativeQuery = true which violates R11"
                    ));
                }
            }
        });
```

### 7. Multi-Schema JPA Isolation (R11, Checklist #27)
JPA entities in one persistence package MUST NOT reference JPA entities in another module, schema, or service via object references (`@OneToMany`, `@ManyToOne`, `@ManyToMany`). References across schemas or services must use logical IDs.

### 8. Transaction Demarcation Rules (R16, Checklist #4)
`@Transactional` MUST NOT be placed on Controllers, Services, Mappers, Assemblers, or Policies. It belongs strictly on CQRS Handlers and inbound/outbound persistence or inbox adapters.

```java
@ArchTest
static final ArchRule transactional_prohibited_on_controllers_and_services =
    classes()
        .that().haveSimpleNameEndingWith("Controller")
        .or().haveSimpleNameEndingWith("Service")
        .or().haveSimpleNameEndingWith("Mapper")
        .or().haveSimpleNameEndingWith("Assembler")
        .or().haveSimpleNameEndingWith("Policy")
        .should().notBeAnnotatedWith(org.springframework.transaction.annotation.Transactional.class);
```

### 9. Record Immutability for DTOs, Contracts, and CQRS Messages (R6, R8, Checklist #9)
Commands, Queries, Results, HTTP Contracts, Event Contracts, and REST DTOs MUST be Java `record` types.

### 10. Event Broker Dependency Isolation (R12, R17)
Kafka/Redpanda client dependencies (`org.springframework.kafka..`, `org.apache.kafka..`) MUST be confined to `redpanda-adapter` and service runtime wiring—never in `*-domain`, `*-application`, `*-adapter-persistence`, or `*-event-contract`.

---

## Test Placement & Execution

- **Shared rule presets (`grab/archunit-rules`, test-scoped):** Do NOT copy-paste ArchUnit rule definitions into individual modules. Add `<artifactId>archunit-rules</artifactId>` (scope `test` inherited from root `pom.xml`) and call the preset matching the module layer:
  - `DomainArchRules.checkAll("com.{bc}.domain")` — pure `*-domain` modules
  - `ApplicationArchRules.checkAll("com.{bc}.application")` — `*-application` modules
  - `PersistenceArchRules.checkAll("com.{bc}.adapter.persistence")` — `*-adapter-persistence` modules
  - `ContractArchRules.checkAll("com.grab.service.contract.{http|event}.{group}")` — `*-http-contract` / `*-event-contract`
  - `DomainServiceArchRules` — headless domain services (includes `noAdaptersOrPortImplementationsInConfig`, `sharedInternalConfigMustNotDependOnDomainAdaptersOrOutboundPorts`, `checkCrossContextIsolation`, `inboundHttpAdaptersMustNotInjectRepositoriesHandlersOrUseCases`, `httpMappersMustNotDependOnRepositoriesBusesOrServices`, `queryHandlersMustNotDependOnRepositories`, scoped bus qualifiers, `@Transactional` bans)
  - `BffArchRules` — Platform BFFs (`seller-bff`: `CommandService`/`QueryService` isolation, `@Transactional` ban, DTO record check, no domain/persistence leaks)
  - `PlatformKitArchRules` — `checkCorePurity` (`framework`, `security-core`) and `checkAdapterDecoupling` (`logger-slf4j`, `storage-adapter-s3`, `scheduling-infrastructure`, `manifest-adapter-persistence`, `security-adapter`, `workflow-infrastructure`)
- **Minimal template for any new module:**
  ```java
  class {Module}ArchitectureTest {
      @Test
      void conformsToArchitectureRules() {
          DomainArchRules.checkAll("com.{bc}.domain");
      }
  }
  ```
- **Legacy violations:** If an existing module has pre-existing violations outside the current task scope, freeze them with `FreezingArchRule` and set `freeze.store.default.allowStoreCreation=false` / `allowStoreUpdate=false` in `src/test/resources/archunit.properties` after generating the baseline store so no new violations can slip in.
- Place service architecture tests in `service/{group}/{group}-service/src/test/java/com/grab/service/{group}/ServiceArchitectureTest.java`, `service/seller-bff/src/test/java/com/grab/service/sellerbff/SellerBffArchitectureTest.java`, and `service/authorization-server/src/test/java/com/grab/service/authorizationserver/AuthorizationServerArchitectureTest.java`.
- Ensure ArchUnit runs as part of standard `mvn test` without requiring external services or Docker containers.
