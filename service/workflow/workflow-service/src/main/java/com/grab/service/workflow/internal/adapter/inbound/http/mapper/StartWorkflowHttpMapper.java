package com.grab.service.workflow.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.workflow.StartWorkflowHttpRequest;
import com.grab.service.contract.http.workflow.WorkflowStartHttpResponse;
import com.grab.service.workflow.internal.model.StartMessage;
import com.grab.service.workflow.internal.model.StartResult;
import com.grab.service.workflow.internal.command.model.StartWorkflowRuntimeCommand;
import com.grab.service.workflow.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class StartWorkflowHttpMapper {

    public abstract StartMessage toMessage(StartWorkflowHttpRequest request);

    public StartWorkflowRuntimeCommand toCommand(StartWorkflowHttpRequest request) {
        return new StartWorkflowRuntimeCommand(toMessage(request));
    }

    public abstract WorkflowStartHttpResponse toResponse(StartResult result);
}
