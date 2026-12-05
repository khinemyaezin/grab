package com.grab.service.workflow.internal.adapter.inbound.http;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.service.contract.http.workflow.CancelWorkflowHttpRequest;
import com.grab.service.contract.http.workflow.RetryIncidentHttpRequest;
import com.grab.service.contract.http.workflow.StartWorkflowHttpRequest;
import com.grab.service.contract.http.workflow.WorkflowOperationHttpResponse;
import com.grab.service.contract.http.workflow.WorkflowStartHttpResponse;
import com.grab.service.workflow.internal.adapter.inbound.http.mapper.CancelWorkflowHttpMapper;
import com.grab.service.workflow.internal.adapter.inbound.http.mapper.RetryWorkflowIncidentHttpMapper;
import com.grab.service.workflow.internal.adapter.inbound.http.mapper.StartWorkflowHttpMapper;
import com.grab.service.workflow.internal.command.model.CancelWorkflowRuntimeCommand;
import com.grab.service.workflow.internal.command.model.RetryWorkflowIncidentCommand;
import com.grab.service.workflow.internal.command.model.StartWorkflowRuntimeCommand;
import com.grab.service.workflow.internal.error.WorkflowServiceException;
import com.grab.service.workflow.internal.model.OperationResult;
import com.grab.service.workflow.internal.model.StartResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/workflows")
public class WorkflowRuntimeCommandHttpAdapter {

    private final CommandBus commandBus;
    private final StartWorkflowHttpMapper startMapper;
    private final CancelWorkflowHttpMapper cancelMapper;
    private final RetryWorkflowIncidentHttpMapper retryIncidentMapper;

    public WorkflowRuntimeCommandHttpAdapter(
            @Qualifier("workflowCommandBus") CommandBus commandBus,
            StartWorkflowHttpMapper startMapper,
            CancelWorkflowHttpMapper cancelMapper,
            RetryWorkflowIncidentHttpMapper retryIncidentMapper
    ) {
        this.commandBus = commandBus;
        this.startMapper = startMapper;
        this.cancelMapper = cancelMapper;
        this.retryIncidentMapper = retryIncidentMapper;
    }

    @PostMapping("/start")
    public ResponseEntity<WorkflowStartHttpResponse> start(@RequestBody StartWorkflowHttpRequest request) {
        StartWorkflowRuntimeCommand command = startMapper.toCommand(request);
        StartResult result = WorkflowServiceException.translate(() -> commandBus.dispatch(command));
        WorkflowStartHttpResponse response = startMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{executionId}/cancel")
    public ResponseEntity<WorkflowOperationHttpResponse> requestCancellation(
            @PathVariable String executionId,
            @RequestBody CancelWorkflowHttpRequest request
    ) {
        CancelWorkflowRuntimeCommand command = cancelMapper.toCommand(executionId, request);
        OperationResult result = WorkflowServiceException.translate(() -> commandBus.dispatch(command));
        WorkflowOperationHttpResponse response = cancelMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{executionId}/retry-incident")
    public ResponseEntity<WorkflowOperationHttpResponse> retryIncident(
            @PathVariable String executionId,
            @RequestBody RetryIncidentHttpRequest request
    ) {
        RetryWorkflowIncidentCommand command = retryIncidentMapper.toCommand(executionId, request);
        OperationResult result = WorkflowServiceException.translate(() -> commandBus.dispatch(command));
        WorkflowOperationHttpResponse response = retryIncidentMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }
}
