package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.ReplaceAccessHttpRequest;
import com.grab.service.contract.http.account.identity.RevokeAccessHttpRequest;
import com.identity.application.model.write.ReplaceAccessCommand;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ReplaceAccessHttpMapper {

    public abstract ReplaceAccessCommand toCommand(ReplaceAccessHttpRequest request);

    @Mapping(target = "previousRoleCode", source = "roleCode")
    @Mapping(target = "replacementRoleCode", expression = "java(null)")
    @Mapping(target = "authorityCodes", expression = "java(java.util.Set.of())")
    public abstract ReplaceAccessCommand toRevokeCommand(RevokeAccessHttpRequest request);
}
