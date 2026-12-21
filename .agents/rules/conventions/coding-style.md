---
trigger: always_on
---

# R20. Coding Style

Load when writing or refactoring Java in this repo.

## MUST

- Extract intermediate variables.
- Use descriptive names for those intermediates.

## MUST NOT

- Nest function invocations, for example `doSomething(doA(doB()))` (exception: `linkTo(methodOn(...))` required by R9 HATEOAS link builders).
- Do not add comments anywhere in the codebase.
- Do not use inline package names; instead use imports (for example avoid `com.example.Child`).
- Adhere to strict explicit typing. Do not use `var` anywhere in Java code.
- Do not instantiate `new CommonId(...)` anywhere in production code (`src/main/java/`) outside `com.grab.framework.id.impl.UuidGenerator`; always use `IdGenerator` (or `IdMapper` in MapStruct mappers). Concrete `CommonId` is permitted only in tests (`src/test/java/`).
