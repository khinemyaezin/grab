package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.AccessAssignmentHttpResponse;
import com.identity.application.model.read.ListAccessAssignmentsQuery;
import com.identity.application.model.write.AccessAssignmentResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ListAccessAssignmentsHttpMapper {

    public abstract ListAccessAssignmentsQuery toQuery(String userId, String actorScopeKey, String actorScopeId);

    public abstract AccessAssignmentHttpResponse toResponse(AccessAssignmentResult result);
}
