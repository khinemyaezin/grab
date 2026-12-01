package com.grab.service.workflow.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.workflow.CancelWorkflowHttpRequest;
import com.grab.service.contract.http.workflow.WorkflowOperationHttpResponse;
import com.grab.service.workflow.internal.model.CancelMessage;
import com.grab.service.workflow.internal.model.OperationResult;
import com.grab.service.workflow.internal.command.model.CancelWorkflowRuntimeCommand;
import com.grab.service.workflow.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CancelWorkflowHttpMapper {

    @Mapping(target = "executionId", source = "executionId")
    @Mapping(target = "callerScope", source = "request.callerScope")
    @Mapping(target = "reason", source = "request.reason")
    public abstract CancelMessage toMessage(String executionId, CancelWorkflowHttpRequest request);

    public CancelWorkflowRuntimeCommand toCommand(String executionId, CancelWorkflowHttpRequest request) {
        return new CancelWorkflowRuntimeCommand(toMessage(executionId, request));
    }

    public abstract WorkflowOperationHttpResponse toResponse(OperationResult result);
}
