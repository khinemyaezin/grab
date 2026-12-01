package com.grab.service.workflow.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.workflow.WorkflowIncidentHttpResponse;
import com.grab.service.workflow.internal.model.WorkflowIncidentView;
import com.grab.service.workflow.internal.config.CentralMapperConfig;
import com.grab.service.workflow.internal.query.model.ListWorkflowRuntimeIncidentsQuery;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ListWorkflowRuntimeIncidentsHttpMapper {

    public abstract ListWorkflowRuntimeIncidentsQuery toQuery(String callerScope, int page, int size);

    public abstract WorkflowIncidentHttpResponse toResponse(WorkflowIncidentView result);
}
