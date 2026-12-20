package com.grab.service.workflow.internal.adapter.inbound.http;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.service.contract.http.workflow.AcceptWorkflowSignalHttpRequest;
import com.grab.service.contract.http.workflow.WorkflowSignalHttpResponse;
import com.grab.service.workflow.internal.adapter.inbound.http.mapper.AcceptWorkflowSignalHttpMapper;
import com.grab.service.workflow.internal.command.model.AcceptWorkflowSignalCommand;
import com.grab.service.workflow.internal.error.WorkflowServiceException;
import com.grab.service.workflow.internal.model.SignalResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/workflows/signals")
public class WorkflowRuntimeSignalHttpAdapter {

    private final CommandBus commandBus;
    private final AcceptWorkflowSignalHttpMapper acceptMapper;

    public WorkflowRuntimeSignalHttpAdapter(
            @Qualifier("workflowCommandBus") CommandBus commandBus,
            AcceptWorkflowSignalHttpMapper acceptMapper
    ) {
        this.commandBus = commandBus;
        this.acceptMapper = acceptMapper;
    }

    @PostMapping
    public ResponseEntity<WorkflowSignalHttpResponse> accept(@RequestBody AcceptWorkflowSignalHttpRequest request) {
        AcceptWorkflowSignalCommand command = acceptMapper.toCommand(request);
        SignalResult result = WorkflowServiceException.translate(() -> commandBus.dispatch(command));
        WorkflowSignalHttpResponse response = acceptMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }
}
