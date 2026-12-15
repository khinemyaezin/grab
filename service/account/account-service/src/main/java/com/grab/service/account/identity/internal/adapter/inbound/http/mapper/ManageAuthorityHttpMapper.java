package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.identity.application.model.write.ManageAuthorityCommand;
import org.mapstruct.Mapper;

import java.util.Set;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ManageAuthorityHttpMapper {

    public ManageAuthorityCommand toCommand(
            String roleCode,
            String authorityCode,
            boolean grant,
            Set<String> allowedAuthorityCodes) {
        return new ManageAuthorityCommand(roleCode, authorityCode, grant, allowedAuthorityCodes);
    }
}
