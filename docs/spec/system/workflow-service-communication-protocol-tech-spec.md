# Workflow Runtime Communication Protocol

The active protocol is exposed by the standalone `workflow-service` (`com.grab.service.workflow`) using API-only records from `workflow-http-contract` (`com.grab.service.contract.http.workflow`) and Redpanda-backed transactional outbox events:

- **Internal Command HTTP Adapter (`/internal/v1/workflows/start`)**: Accepts `StartWorkflowHttpRequest` and returns `WorkflowStartHttpResponse`, dispatching `StartWorkflowRuntimeCommand` on `workflowCommandBus`.
- **Internal Signal HTTP Adapter (`/internal/v1/workflows/signals`)**: Accepts `AcceptWorkflowSignalHttpRequest` and returns `WorkflowSignalHttpResponse`, dispatching `AcceptWorkflowSignalCommand` on `workflowCommandBus`.
- **Internal Query HTTP Adapter (`/internal/v1/workflows/executions/{executionId}` and `/nodes`)**: Returns `WorkflowRuntimeHttpResponse` and `List<WorkflowNodeHttpResponse>`, dispatching `GetWorkflowRuntimeExecutionQuery` and `ListWorkflowRuntimeNodesQuery` on `workflowQueryBus`.
- **Asynchronous Event Choreography (`WorkflowRedpandaEventContractsConfig`)**: Publishes `WorkflowTaskDispatchEvent` (`workflow.task.dispatched`, v1) via `workflow_outbox_events` and consumes `WorkflowTaskOutcomeEvent` (`workflow.task.outcome`, v1) via `WorkflowTaskOutcomeEventListener`.

See [Workflow Headless Runtime & Protocol Tech Spec](workflow-headless-runtime-and-protocol-tech-spec.md) and [Custom Ecommerce Workflow Framework](workflow-framework-tech-spec.md) for detailed contracts and verification scenarios.
