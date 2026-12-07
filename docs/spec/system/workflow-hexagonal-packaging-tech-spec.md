# Workflow Hexagonal Packaging

The workflow orchestration runtime is packaged across pure domain, shared infrastructure, and standalone service modules:

- `workflow-domain/workflow-core`: Pure Java 21 DSL (`WorkflowBuilder`), immutable `WorkflowDefinition` and node models, deterministic `WorkflowTransitionEngine`, `DefaultWorkflowRuntime`, and runtime SPI ports under `io.workflow.domain.*` with zero third-party dependencies.
- `workflow-domain/workflow-participant`: Participant step handler contracts (`WorkflowStepHandler`, `CompensableStepHandler`), dispatch/outcome messages, and step receipt SPIs.
- `workflow-domain/workflow-testkit`: `WorkflowTestHarness`, in-memory stores, runtime contract tests, and `WorkflowArchitectureTest`.
- `workflow-infrastructure`: PostgreSQL/JPA persistence adapters, `WorkflowSnapshotCodec`, pessimistic timer lease scheduler (`JpaWorkflowTimerScheduler`), `OutboxWorkflowDispatchPublisher`, and `WorkflowStepDispatchExecutor`.
- `service/workflow/workflow-http-contract` & `service/workflow/workflow-event-contract`: API-only immutable contract modules for internal HTTP and integration event payloads.
- `service/workflow/workflow-service`: Standalone headless Spring Boot service (`com.grab.service.workflow`) hosting `/internal/v1/workflows/...` HTTP adapters, scoped `workflowCommandBus` / `workflowQueryBus`, `@WorkflowTransactional` handlers, `WorkflowTimerWorker`, and `OutboxModule`.

See [Custom Ecommerce Workflow Framework](workflow-framework-tech-spec.md) and [Workflow Orchestration System Design](../../system-design/004-workflow_orchestration_system_design.md) for the complete architecture and verification matrix.
