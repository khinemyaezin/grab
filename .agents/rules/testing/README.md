# Testing Rules & Guidelines

Load this directory when writing, refactoring, or reviewing unit, integration, and architecture tests across any module.

## Category Overview

Testing in this repository mirrors the **Hexagonal / Clean Architecture + CQRS + Microservice** design. Each layer has strict test boundaries, frameworks, and isolation rules:

| Rule File | Topic | Scope | Primary Framework |
|:---|:---|:---|:---|
| [jpa-testcontainers.md](jpa-testcontainers.md) | JPA Repository & Adapter Integration | `{bc}-adapter-persistence` | Testcontainers (`JdbcDatabaseContainer`, e.g. PostgreSQL), `@DataJpaTest`, AssertJ |
| [archunit.md](archunit.md) | Architecture & Invariant Conformance | All modules & `service/*` | ArchUnit (`archunit-junit5`) |

---

## Testing Strategy by Layer

### 1. Pure Domain (`{bc}-domain`)
- **Type**: Pure Unit Tests.
- **Framework**: JUnit 5 + AssertJ.
- **Rules**:
  - **ZERO Spring Context**: Never annotate domain tests with `@SpringBootTest`, `@ExtendWith(SpringExtension.class)`, or any Spring framework class.
  - Test aggregate invariants, value object validation & immutability, domain services, domain specifications, business policies, encapsulation (no unguarded mutation), and domain event publication (`pullEvents()` / `getEvents()`, never emitted during reconstitution).
  - Execution speed MUST be sub-millisecond per test.

### 2. Application Layer (`{bc}-application`)
- **Type**: Use Case & Handler Unit Tests.
- **Framework**: JUnit 5 + Mockito (`@ExtendWith(MockitoExtension.class)`) or lightweight domain stubs.
- **Rules**:
  - Mock outbound port interfaces (`{Domain}Repository`, `{Domain}QueryPort`, inter-service outbound ports).
  - Verify use case orchestration, domain event publishing, and sealed error propagation.
  - Do NOT load Spring context for simple use case or handler logic.

### 3. Persistence Adapters (`{bc}-adapter-persistence`)
- **Type**: Integration Tests with Real Containerized Database.
- **Framework**: **Testcontainers** (`JdbcDatabaseContainer` matching module database: PostgreSQL) + Spring Boot `@DataJpaTest`.
- **Rules**:
  - Detailed in [jpa-testcontainers.md](jpa-testcontainers.md).
  - All repository tests MUST run against the module's target database engine via Testcontainers. Do not use mismatched in-memory databases (e.g. H2) that hide dialect differences.
  - Test Spring Data derived queries, JPQL `@Query`, Criteria Specifications, outbox/inbox repositories, and entity-to-view mapping.

### 4. Standalone Services, BFFs & Event Transport (`service/*`, `redpanda-adapter`)
- **Type**: Slice Tests (`@WebMvcTest`), HTTP/Contract Tests, and Broker Integration Tests.
- **Framework**: MockMvc + `@MockitoBean` / `@MockBean`, Testcontainers (PostgreSQL & Redpanda for outbox/broker transport).
- **Rules**:
  - **Platform BFF (`seller-bff`)**: Test controllers via `@WebMvcTest` for HTTP status codes, Bean Validation, OIDC/security perimeter authorization, `GlobalApiExceptionHandler` `ProblemDetail` mapping, and HATEOAS links.
  - **Authorization Server (`authorization-server`)**: Test OAuth2/OIDC endpoints, context selection, registration/SCIM flows, and PostgreSQL persistence.
  - **Domain Services (`*-service`)**: Test internal `*HttpAdapter`s (`/internal/v1/...`), `InternalHttpExceptionHandler` error mapping, and outbox/Redpanda event producer-consumer roundtrips with PostgreSQL + Redpanda Testcontainers.

### 5. Architectural Invariants
- **Type**: Automated Static Bytecode Architecture Tests.
- **Framework**: **ArchUnit**.
- **Rules**:
  - Detailed in [archunit.md](archunit.md).
  - Automatically enforce all non-negotiable repository invariants (CQRS isolation, dependency direction, no native queries, no `@Transactional` on controllers/services, scoped bus qualifiers, HTTP/event contract purity).
