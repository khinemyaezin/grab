# R16. Transactions

Load when adding transactional annotations or deciding where a transaction starts.

## Database-per-Service & Per-Module Transaction Managers

Each standalone service configures a dedicated `DataSource` (`{group}DataSource`), while each bounded-context module inside that service configures its own isolated `EntityManagerFactory` and `PlatformTransactionManager`:

- **`account-service`** (`accountDataSource`):
  - `identityTransactionManager` (Schema: `identity`) -> `@IdentityTransactional`, `@IdentityReadTransactional`
  - `merchantTransactionManager` (Schema: `merchant`) -> `@MerchantTransactional`, `@MerchantReadTransactional`
  - `customerTransactionManager` (Schema: `customer`) -> `@CustomerTransactional`, `@CustomerReadTransactional`
- **`merchandising-service`** (`merchandisingDataSource`):
  - `catalogTransactionManager` (Schema: `catalog`) -> `@CatalogTransactional`, `@CatalogReadTransactional`
  - `inventoryTransactionManager` (Schema: `inventory`) -> `@InventoryTransactional`, `@InventoryReadTransactional`
  - `pricingTransactionManager` (Schema: `pricing`) -> `@PricingTransactional`, `@PricingReadTransactional`
- **`channel-service`** (`channelDataSource`):
  - `salesChannelTransactionManager` (Schema: `saleschannel`) -> `@SalesChannelTransactional`, `@SalesChannelReadTransactional`
  - `regionTransactionManager` (Schema: `region`) -> `@RegionTransactional`, `@RegionReadTransactional`
  - `discoveryTransactionManager` (Schema: `discovery`) -> `@DiscoveryTransactional`, `@DiscoveryReadTransactional`
- **`checkout-service`** (`checkoutDataSource`):
  - `cartTransactionManager` (Schema: `cart`) -> `@CartTransactional`, `@CartReadTransactional`
- **`workflow-service`** (`workflowsDataSource`):
  - `workflowsTransactionManager` -> `@WorkflowTransactional`, `@WorkflowReadTransactional`

## MUST

- Each bounded-context module uses its dedicated transactional meta-annotations binding to its module `PlatformTransactionManager`:
  - Write: `@{Module}Transactional` (e.g. `@IdentityTransactional`, `@CatalogTransactional`, `@CartTransactional`)
  - Read: `@{Module}ReadTransactional` (read-only optimization)
- Demarcate transactions on **CQRS Handlers** (`CommandHandler` / `QueryHandler`) and inbound/outbound persistence or inbox adapters only.
- Each transaction SHOULD mutate **at most one aggregate root** (`domain/aggregates.md`). Propagate side effects to other aggregates via domain/integration events and the Transactional Outbox pattern.
- The handler or adapter demarcates the transactional unit of work; business decisions inside that unit belong to value objects, aggregates, domain services, and policies.
- Annotate outbound HTTP adapter methods invoked within a transactional flow with `@{Module}Transactional(propagation = Propagation.NOT_SUPPORTED)` (or execute HTTP I/O outside DB transactions) so remote calls do not hold database connections open.

## MUST NOT

- Put `@Transactional` (or module equivalents) on BFF controllers, BFF services, BFF CQRS handlers, internal `*HttpAdapter`s, mappers, assemblers, or domain policies.
- Attempt cross-schema or cross-service distributed transactions (2PC / JTA). Cross-schema and cross-service consistency MUST be achieved asynchronously via the Transactional Outbox pattern.
