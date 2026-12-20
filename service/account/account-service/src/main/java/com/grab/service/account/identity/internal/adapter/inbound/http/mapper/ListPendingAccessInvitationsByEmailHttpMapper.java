package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.AccessInvitationHttpResponse;
import com.identity.application.model.read.ListPendingAccessInvitationsByEmailQuery;
import com.identity.application.model.write.AccessInvitationResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ListPendingAccessInvitationsByEmailHttpMapper {

    public abstract ListPendingAccessInvitationsByEmailQuery toQuery(String inviteeEmail, String scopeKey);

    public abstract AccessInvitationHttpResponse toResponse(AccessInvitationResult result);
}
