package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.RevokeSessionsByScopeHttpRequest;
import com.identity.application.model.write.RevokeSessionsByScopeCommand;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class)
public abstract class RevokeSessionsByScopeHttpMapper {

    public abstract RevokeSessionsByScopeCommand toCommand(RevokeSessionsByScopeHttpRequest request);
}
