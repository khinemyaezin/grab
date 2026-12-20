# workflow-domain

Zero-dependency, deterministic workflow orchestration core SDK for Java 21.

## Modules

| Module | Description |
| :--- | :--- |
| `workflow-core` | Pure JDK 21 workflow primitives, typed authoring DSL, AST, validator, pure deterministic transition engine with saga compensation, and hexagonal runtime ports/SPIs. |
| `workflow-participant` | LSP-compliant participant step handler hierarchy, idempotency receipts, and transport-agnostic wire records. |
| `workflow-testkit` | In-memory SPI fakes, pre-wired test harness, contract tests, and ArchUnit governance suite. |

## Build & Verify

```bash
mvn clean verify
```

## Architecture & System Design

See [ARCHITECTURE.md](ARCHITECTURE.md) for the lightweight architecture overview and links to each submodule's `ARCHITECTURE.md`.
