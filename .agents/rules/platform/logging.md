# R18. Logging & Distributed Tracing

Load when adding log statements or configuring request/async/scheduled tracing in infrastructure, BFF, or service layers.

## MUST

- Infrastructure, BFF, and service application layers use:

```java
private static final Logger log = Loggers.getLogger(<ClassName>.class);
```

- Propagate trace context across HTTP, async, and scheduled boundaries in standalone services:
  - Inbound HTTP requests bind `X-Trace-Id` / `X-Request-Id` into `TraceContext` via `TraceIdFilter` (generating a new trace ID when absent and echoing `X-Trace-Id` on the response).
  - Outbound `WebClient` requests propagate `X-Trace-Id` when present in `TraceContext`.
  - Async executors preserve MDC/trace context via `MdcCopyingTaskDecorator`.
  - Scheduled jobs bind trace context via `ScheduledTraceContextAspect` (and outbox delivery preserves `traceId` in `OutboxEventHeaders`).
