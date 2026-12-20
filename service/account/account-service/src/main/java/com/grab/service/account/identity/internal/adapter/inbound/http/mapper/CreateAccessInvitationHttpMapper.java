package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.AccessInvitationHttpResponse;
import com.grab.service.contract.http.account.identity.CreateAccessInvitationHttpRequest;
import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.model.write.CreateAccessInvitationCommand;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CreateAccessInvitationHttpMapper {

    public abstract CreateAccessInvitationCommand toCommand(CreateAccessInvitationHttpRequest request);

    public abstract AccessInvitationHttpResponse toResponse(AccessInvitationResult result);
}
