package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.AcceptAccessInvitationHttpRequest;
import com.grab.service.contract.http.account.identity.AccessAssignmentHttpResponse;
import com.identity.application.model.write.AcceptAccessInvitationCommand;
import com.identity.application.model.write.AccessAssignmentResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class AcceptAccessInvitationHttpMapper {

    @Mapping(source = "request.invitationId", target = "invitationId")
    @Mapping(source = "request.acceptanceToken", target = "acceptanceToken")
    @Mapping(source = "request.expectedScopeKey", target = "expectedScopeKey")
    @Mapping(source = "request.expectedScopeId", target = "expectedScopeId")
    @Mapping(source = "userId", target = "userId")
    @Mapping(source = "userEmail", target = "userEmail")
    public abstract AcceptAccessInvitationCommand toCommand(
            AcceptAccessInvitationHttpRequest request,
            String userId,
            String userEmail
    );

    public abstract AccessAssignmentHttpResponse toResponse(AccessAssignmentResult result);
}
