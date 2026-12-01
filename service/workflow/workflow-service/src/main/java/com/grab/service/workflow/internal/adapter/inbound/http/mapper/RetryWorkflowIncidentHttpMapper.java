package com.grab.service.workflow.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.workflow.RetryIncidentHttpRequest;
import com.grab.service.contract.http.workflow.WorkflowOperationHttpResponse;
import com.grab.service.workflow.internal.model.OperationResult;
import com.grab.service.workflow.internal.model.RetryIncidentMessage;
import com.grab.service.workflow.internal.command.model.RetryWorkflowIncidentCommand;
import com.grab.service.workflow.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class RetryWorkflowIncidentHttpMapper {

    @Mapping(target = "executionId", source = "executionId")
    @Mapping(target = "callerScope", source = "request.callerScope")
    @Mapping(target = "reason", source = "request.reason")
    public abstract RetryIncidentMessage toMessage(String executionId, RetryIncidentHttpRequest request);

    public RetryWorkflowIncidentCommand toCommand(String executionId, RetryIncidentHttpRequest request) {
        return new RetryWorkflowIncidentCommand(toMessage(executionId, request));
    }

    public abstract WorkflowOperationHttpResponse toResponse(OperationResult result);
}
