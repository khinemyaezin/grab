package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.AccessInvitationHttpResponse;
import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.model.write.DeclineAccessInvitationCommand;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class DeclineAccessInvitationHttpMapper {

    public abstract DeclineAccessInvitationCommand toCommand(
            String invitationId,
            String userId,
            String userEmail
    );

    public abstract AccessInvitationHttpResponse toResponse(AccessInvitationResult result);
}
