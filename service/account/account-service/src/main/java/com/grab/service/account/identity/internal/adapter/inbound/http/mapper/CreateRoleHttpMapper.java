package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.CreateRoleHttpRequest;
import com.grab.service.contract.http.account.identity.RoleItemHttpResponse;
import com.identity.application.model.write.CreateRoleCommand;
import com.identity.application.model.write.RoleResult;
import org.mapstruct.Mapper;

import java.util.Set;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CreateRoleHttpMapper {

    public CreateRoleCommand toCommand(CreateRoleHttpRequest request, Set<String> allowedAuthorityCodes) {
        return new CreateRoleCommand(
                request.roleCode(),
                request.name(),
                request.description(),
                request.authorityCodes(),
                allowedAuthorityCodes
        );
    }

    public abstract RoleItemHttpResponse toResponse(RoleResult result);
}
