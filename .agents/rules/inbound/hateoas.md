# R9. HATEOAS

Load when adding links, assemblers, root controllers, or HAL configuration.

## Scope & Architectural Placement

- **Platform BFF Boundary Only**: HATEOAS model assemblers and hypermedia navigation affordances belong **strictly to the Platform BFF layer** (`service/seller-bff` and any future BFFs).
- **Headless Domain Exemption**: Domain services (`account-service`, `merchandising-service`, `channel-service`, `checkout-service`, `workflow-service`) and `*-http-contract` modules MUST NOT produce HATEOAS `EntityModel`, `PagedModel`, or `RepresentationModel` payloads. They return pure `*HttpResponse` records.

## Implementation

- Location: `service/{bff}/.../internal/adapter/inbound/rest/assembler/` and `.../hateoas/`.
- `@Component`, implements `RepresentationModelAssembler<ResponseDto, EntityModel<ResponseDto>>`.
- Use `linkTo(methodOn(XxxController.class).methodName(...))`. Never manual URL strings except root entry points if needed.
- Pass `null` for `@RequestBody`, `@RequestHeader`, `@AuthenticationPrincipal`, `Pageable`, and `PagedResourcesAssembler` params in `methodOn()`.

## Assembler Granularity

- Entity-level: `{Entity}ModelAssembler` for shared links reused across endpoints.
- Per-operation: `{Action}{Entity}ModelAssembler` when the response DTO or link set is operation-specific. Prefer this when command/query results have distinct shapes or navigation.
- Both styles are valid. Choose based on whether links/DTO are shared or operation-specific.

## Rel Naming

Use inline string literals. No `LinkRelations` constants class.

| Link type | Rel pattern |
|---|---|
| Self | `self` via `.withSelfRel()` |
| Retrieve | `get-{entity}` |
| List collection | `list-{entities}` |
| Search/filter | `search-{entities}` |
| Create | `create-{entity}` |
| Update | `update-{entity}` |
| Delete | `delete-{entity}` |
| State transition | `{action}-{entity}` |
| Qualified action | `{action}-{entity}-{qualifier}` |
| Subresource | `get-{entity}-{subresource}`, `list-{entity}-{subresources}` |

Rules: kebab-case, action-first, plural for collections, never `paged-*`, never `edit-*`, never bare entity nouns.

## Self-Link

- `self` only for the canonical GET endpoint that returns the exact representation.
- Command-result DTOs use `get-{entity}` instead of `self` (e.g. `toCommandModel(...)`).

## PagedModel Links

- Every `PagedModel` MUST expose `list-{entities}`.
- Add `create-{entity}` when creation is available.
- Add links on `PagedModel` after `pagedAssembler.toModel(...)` (or inside `assembler.toPageModel(...)`).

## API Discovery Tiers in Platform BFFs

1. Tier 1: `SellerApiRootController` at `GET /api/v1` links to all resource roots.
2. Tier 2: `Seller{Context}RootController` (e.g. `SellerCatalogRootController` at `/api/v1/catalog`) links to top-level resources plus cross-resource entry points.
3. Tier 3: Individual resource endpoints.

- Root endpoints return `ResponseEntity<RepresentationModel<?>>` with `MediaTypes.HAL_JSON_VALUE`.

## Bare EntityModel

- `EntityModel.of(dto)` without links is acceptable for bulk/utility/audit endpoints.
- Prefer adding a meaningful navigation link.

## Cross-Resource Link Relations in Platform BFFs

HATEOAS links may point across domain contexts for UI/workflow discovery inside the BFF.

### MUST

- Centralize reusable link builders inside `service/{bff}/.../internal/adapter/inbound/rest/hateoas/{Scope}ApiLinks.java` (e.g. `SellerProductApiLinks`, `SellerMerchantApplicationApiLinks`, `SellerDiscoveryApiLinks`).
- Build links using `linkTo(methodOn(...))`—never hardcoded path strings.
- Keep consistent `rel` names matching the owning resource root. Do not invent parallel rel synonyms for the same endpoint.

### MUST NOT

- Proxy or re-implement another resource's list/search/get under an unrelated API path solely to attach a HATEOAS link.
- Hardcode absolute/relative URL strings in assemblers or root controllers.
- Leak HATEOAS models or `org.springframework.hateoas` into domain services or `*-http-contract` modules.
