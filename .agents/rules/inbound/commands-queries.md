# R6. Command, Query, and Result Records

Load when creating or changing Command, Query, or Result types.

## MUST

- Java `record` implementing `Command<R>` or `Query<R>`
- Use `Id` from `framework` for entity identifiers in `{bc}-application` commands, queries, and results, not raw `String`
- BFF orchestration commands/queries (`service/{bff}/.../internal/command/model/` & `query/model/`) and HTTP contract records (`*-http-contract`) may use `String` identifiers for JSON/HTTP boundary serialization
- Paginated queries: `R = Page<XxxResult>`, and the record also implements `PageableQueryRequest`
- Result records use primitives, `String`, and `Id` (in application layer)

## MUST NOT

- Put domain aggregates or JPA entities on Result records.
