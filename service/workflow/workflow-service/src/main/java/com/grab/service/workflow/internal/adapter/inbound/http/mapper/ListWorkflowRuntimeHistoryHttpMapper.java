package com.grab.service.workflow.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.workflow.WorkflowHistoryEntryHttpResponse;
import com.grab.service.workflow.internal.model.WorkflowHistoryEntry;
import com.grab.service.workflow.internal.config.CentralMapperConfig;
import com.grab.service.workflow.internal.query.model.ListWorkflowRuntimeHistoryQuery;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ListWorkflowRuntimeHistoryHttpMapper {

    public abstract ListWorkflowRuntimeHistoryQuery toQuery(String executionId, String callerScope, int page, int size);

    public abstract WorkflowHistoryEntryHttpResponse toResponse(WorkflowHistoryEntry result);
}
