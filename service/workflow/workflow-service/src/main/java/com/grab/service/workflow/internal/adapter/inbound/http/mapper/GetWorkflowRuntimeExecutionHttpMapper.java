package com.grab.service.workflow.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.workflow.WorkflowRuntimeHttpResponse;
import com.grab.service.workflow.internal.model.WorkflowExecutionSummary;
import com.grab.service.workflow.internal.config.CentralMapperConfig;
import com.grab.service.workflow.internal.query.model.GetWorkflowRuntimeExecutionQuery;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetWorkflowRuntimeExecutionHttpMapper {

    public abstract GetWorkflowRuntimeExecutionQuery toQuery(String executionId, String callerScope);

    public abstract WorkflowRuntimeHttpResponse toResponse(WorkflowExecutionSummary result);
}
