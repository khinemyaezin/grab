package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.identity.application.model.write.RemoveRoleCommand;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class RemoveRoleHttpMapper {

    public RemoveRoleCommand toCommand(String roleCode) {
        return new RemoveRoleCommand(roleCode, null);
    }
}
