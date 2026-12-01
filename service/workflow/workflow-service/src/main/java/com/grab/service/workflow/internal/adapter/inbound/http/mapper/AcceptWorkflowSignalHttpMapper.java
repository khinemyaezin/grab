package com.grab.service.workflow.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.workflow.AcceptWorkflowSignalHttpRequest;
import com.grab.service.contract.http.workflow.WorkflowSignalHttpResponse;
import com.grab.service.workflow.internal.model.SignalMessage;
import com.grab.service.workflow.internal.model.SignalResult;
import com.grab.service.workflow.internal.command.model.AcceptWorkflowSignalCommand;
import com.grab.service.workflow.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class AcceptWorkflowSignalHttpMapper {

    public abstract SignalMessage toMessage(AcceptWorkflowSignalHttpRequest request);

    public AcceptWorkflowSignalCommand toCommand(AcceptWorkflowSignalHttpRequest request) {
        return new AcceptWorkflowSignalCommand(toMessage(request));
    }

    public abstract WorkflowSignalHttpResponse toResponse(SignalResult result);
}
