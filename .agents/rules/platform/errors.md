# R15. Errors

Load when adding module errors, exception types, HTTP error translation, or API error responses.

## MUST

- Module-specific `sealed interface {Module}ServiceError extends MessageSource` (or `{Module}DomainError`) with error record subtypes.
- Each error record provides `kind()` -> `ErrorCategory`, `code()` -> i18n key, `args()`.
- Error code convention: `{module-prefix}.{layer}.{entity}.{error_type}`, for example `inv.service.location.not_found`.
- Domain/application exceptions extend `DomainException`.
- **Domain Service HTTP Boundary**: `InternalHttpExceptionHandler` (`@RestControllerAdvice` in `service/{group}/{group}-service/.../internal/adapter/inbound/http/exception/`) catches `DomainException` and returns RFC 7807 `ProblemDetail` carrying `code`, `category`, and `args`.
- **HTTP Consumer Translation**: Outbound HTTP adapters (`*WebClientExecutor`) translate HTTP 4xx `ProblemDetail` payloads into `RemoteDomainException` and HTTP 5xx or transport failures into `DownstreamServiceException`.
- **Platform BFF Boundary**: `GlobalApiExceptionHandler` (`@RestControllerAdvice` in `service/seller-bff/.../internal/adapter/inbound/rest/exception/`) translates `DomainException`, `RemoteDomainException`, `DownstreamServiceException`, and Bean Validation failures into client RFC 7807 `ProblemDetail` responses with custom fields (`code`, `args`, `traceId`, `module`, `retryable`, `retryAfterMs`).
