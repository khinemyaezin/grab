package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.AccessInvitationHttpResponse;
import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.model.write.ResendAccessInvitationCommand;
import org.mapstruct.Mapper;

import java.time.Instant;
import java.util.Set;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ResendAccessInvitationHttpMapper {

    public abstract ResendAccessInvitationCommand toCommand(
            String invitationId,
            Instant expiresAt,
            String actorScopeKey,
            String actorScopeId,
            Set<String> actorRoleCodes
    );

    public abstract AccessInvitationHttpResponse toResponse(AccessInvitationResult result);
}
