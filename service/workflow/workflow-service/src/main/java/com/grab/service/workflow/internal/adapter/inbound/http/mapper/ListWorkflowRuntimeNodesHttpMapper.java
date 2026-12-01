package com.grab.service.workflow.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.workflow.WorkflowNodeHttpResponse;
import com.grab.service.workflow.internal.model.WorkflowNodeView;
import com.grab.service.workflow.internal.config.CentralMapperConfig;
import com.grab.service.workflow.internal.query.model.ListWorkflowRuntimeNodesQuery;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ListWorkflowRuntimeNodesHttpMapper {

    public abstract ListWorkflowRuntimeNodesQuery toQuery(String executionId, String callerScope);

    public abstract WorkflowNodeHttpResponse toResponse(WorkflowNodeView result);
}
