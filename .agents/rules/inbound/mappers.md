# R5. Mappers

Load when creating or changing MapStruct mappers.

## Single-Operation Mapper Invariant

**Every inbound operation mapper class MUST strictly handle exactly one command or query operation and return one result class.** Monolithic inbound mappers bundling multiple operations into a single class are strictly prohibited.

## MUST

### 1. Domain Service Internal HTTP Mappers (`service/{group}/{group}-service/`)
- One mapper class per operation: `service/{group}/{group}-service/.../{domain}/internal/adapter/inbound/http/mapper/{Action}HttpMapper.java`.
- Annotate with `@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)`.
- Declare as `public abstract class` (not an interface).
- Provide strictly two mapping directions for that operation:
  - `toCommand(...)` -> `Command<R>`, or `toQuery(...)` -> `Query<R>`
  - `toResponse(Result)` -> `*HttpResponse` record (from `*-http-contract`)
- Maximize MapStruct automatic mapping: use `@Mapping(...)` for field renamings, identifier conversions (`IdMapper`), and collections. Avoid procedural loops.

### 2. Platform BFF REST Mappers (`service/{bff}/`)
- One mapper class per REST operation: `service/{bff}/.../internal/adapter/inbound/rest/mapper/{Action}Seller{Entity}Mapper.java` (or `{Action}{Entity}RequestMapper.java`).
- Annotate with `@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)`.
- Declare as `public abstract class`.
- Provide strictly:
  - `toCommand(actorOrScopeId..., dto)` -> `Command<R>`, or `toQuery(dto, pageable...)` -> `Query<R>`
  - `toResponse(OutboundResult)` -> Response DTO

### 3. Outbound HTTP Client Mappers (`.../adapter/outbound/http/mapper/`)
- File: `.../internal/adapter/outbound/http/mapper/{Client}HttpClientMapper.java`.
- Annotate with `@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)`.
- Declare as `public abstract class`.
- Map between BFF/domain outbound port records (`*Record` / `*OutboundResult`) and `*-http-contract` `*HttpRequest` / `*HttpResponse` records.

## MUST NOT

- Combine multiple command or query operations inside a single inbound mapper class.
- Put domain business logic or aggregate validation inside mappers.
- Write manual procedural collection copying when MapStruct can map the types automatically.
