package com.grab.service.workflow.internal.adapter.inbound.http;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.service.contract.http.workflow.StartWorkflowHttpRequest;
import com.grab.service.contract.http.workflow.WorkflowStartHttpResponse;
import com.grab.service.workflow.internal.adapter.inbound.http.mapper.StartWorkflowHttpMapper;
import com.grab.service.workflow.internal.command.model.StartWorkflowRuntimeCommand;
import com.grab.service.workflow.internal.error.WorkflowServiceException;
import com.grab.service.workflow.internal.model.StartResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/workflows")
public class WorkflowRuntimeCommandHttpAdapter {

    private final CommandBus commandBus;
    private final StartWorkflowHttpMapper startMapper;

    public WorkflowRuntimeCommandHttpAdapter(
            @Qualifier("workflowCommandBus") CommandBus commandBus,
            StartWorkflowHttpMapper startMapper
    ) {
        this.commandBus = commandBus;
        this.startMapper = startMapper;
    }

    @PostMapping("/start")
    public ResponseEntity<WorkflowStartHttpResponse> start(@RequestBody StartWorkflowHttpRequest request) {
        StartWorkflowRuntimeCommand command = startMapper.toCommand(request);
        StartResult result = WorkflowServiceException.translate(() -> commandBus.dispatch(command));
        WorkflowStartHttpResponse response = startMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }
}
