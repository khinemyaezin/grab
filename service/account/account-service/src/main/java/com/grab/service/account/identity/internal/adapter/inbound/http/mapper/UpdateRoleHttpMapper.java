package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.RoleItemHttpResponse;
import com.grab.service.contract.http.account.identity.UpdateRoleHttpRequest;
import com.identity.application.model.write.RoleResult;
import com.identity.application.model.write.UpdateRoleCommand;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class UpdateRoleHttpMapper {

    public UpdateRoleCommand toCommand(String roleCode, UpdateRoleHttpRequest request) {
        return new UpdateRoleCommand(
                roleCode,
                null,
                request.name(),
                request.description(),
                request.active(),
                request.authorityCodes()
        );
    }

    public abstract RoleItemHttpResponse toResponse(RoleResult result);
}
