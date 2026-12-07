package com.grab.service.sellerbff.internal.adapter.outbound.http;

import com.grab.service.contract.http.workflow.StartWorkflowHttpRequest;
import com.grab.service.contract.http.workflow.WorkflowNodeHttpResponse;
import com.grab.service.contract.http.workflow.WorkflowRuntimeHttpResponse;
import com.grab.service.contract.http.workflow.WorkflowStartHttpResponse;
import com.grab.service.sellerbff.port.outbound.SellerWorkflowOutboundPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class WorkflowHttpClientAdapter implements SellerWorkflowOutboundPort {

    private static final String SERVICE_NAME = "workflow-service";

    private final WebClient workflowWebClient;
    private final WebClientExecutor executor;

    public WorkflowHttpClientAdapter(
            @Qualifier("workflowWebClient") WebClient workflowWebClient,
            WebClientExecutor executor
    ) {
        this.workflowWebClient = workflowWebClient;
        this.executor = executor;
    }

    @Override
    public StartWorkflowOutboundResult startWorkflow(StartWorkflowOutboundRequest request) {
        StartWorkflowHttpRequest httpRequest = new StartWorkflowHttpRequest(
                request.definitionName(),
                request.definitionVersion(),
                request.payloadVersion(),
                request.callerScope(),
                request.inputJson(),
                request.idempotencyKey()
        );
        WorkflowStartHttpResponse response = executor.call(SERVICE_NAME, () ->
                workflowWebClient.post()
                        .uri("/internal/v1/workflows/start")
                        .bodyValue(httpRequest)
                        .retrieve()
                        .bodyToMono(WorkflowStartHttpResponse.class)
        );
        return new StartWorkflowOutboundResult(
                response.executionId(),
                response.definitionName(),
                response.definitionVersion(),
                response.status(),
                response.startedAt()
        );
    }

    @Override
    public Optional<WorkflowExecutionOutboundResult> findExecution(String executionId, String callerScope) {
        if (executionId == null || executionId.isBlank()) {
            return Optional.empty();
        }
        Optional<WorkflowRuntimeHttpResponse> response = executor.callOptional(SERVICE_NAME, () ->
                workflowWebClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/internal/v1/workflows/executions/{executionId}")
                                .queryParam("callerScope", callerScope)
                                .build(executionId))
                        .retrieve()
                        .bodyToMono(WorkflowRuntimeHttpResponse.class)
        );
        return response.map(WorkflowHttpClientAdapter::toExecutionResult);
    }

    @Override
    public List<WorkflowNodeOutboundResult> listNodes(String executionId, String callerScope) {
        if (executionId == null || executionId.isBlank()) {
            return List.of();
        }
        ParameterizedTypeReference<List<WorkflowNodeHttpResponse>> listType =
                new ParameterizedTypeReference<>() {};
        List<WorkflowNodeHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                workflowWebClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/internal/v1/workflows/executions/{executionId}/nodes")
                                .queryParam("callerScope", callerScope)
                                .build(executionId))
                        .retrieve()
                        .bodyToMono(listType)
        );
        if (responses == null || responses.isEmpty()) {
            return List.of();
        }
        List<WorkflowNodeOutboundResult> results = new ArrayList<>();
        for (WorkflowNodeHttpResponse node : responses) {
            WorkflowNodeOutboundResult item = new WorkflowNodeOutboundResult(
                    node.nodeId(),
                    node.status(),
                    node.attempts(),
                    node.errorMessage()
            );
            results.add(item);
        }
        return List.copyOf(results);
    }

    private static WorkflowExecutionOutboundResult toExecutionResult(WorkflowRuntimeHttpResponse response) {
        return new WorkflowExecutionOutboundResult(
                response.executionId(),
                response.definitionName(),
                response.definitionVersion(),
                response.status(),
                response.createdAt(),
                response.updatedAt(),
                response.resultJson(),
                response.errorMessage(),
                response.failureReason()
        );
    }
}
