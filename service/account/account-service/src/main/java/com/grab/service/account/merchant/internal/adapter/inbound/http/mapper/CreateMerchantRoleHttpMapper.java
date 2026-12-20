package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.RoleItemHttpResponse;
import com.grab.service.contract.http.account.merchant.CreateMerchantRoleHttpRequest;
import com.merchant.application.model.write.CreateMerchantRoleCommand;
import com.merchant.application.model.write.MerchantRoleResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Set;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CreateMerchantRoleHttpMapper {

    @Mapping(source = "merchantId", target = "merchantId")
    @Mapping(source = "request.roleCode", target = "roleCode")
    @Mapping(source = "request.name", target = "name")
    @Mapping(source = "request.description", target = "description")
    @Mapping(source = "request.authorityCodes", target = "authorityCodes")
    @Mapping(source = "actorAuthorities", target = "actorAuthorities")
    @Mapping(source = "scopeKey", target = "scopeKey")
    @Mapping(source = "scopeId", target = "scopeId")
    public abstract CreateMerchantRoleCommand toCommand(
            String merchantId,
            CreateMerchantRoleHttpRequest request,
            Set<String> actorAuthorities,
            String scopeKey,
            String scopeId
    );

    public abstract RoleItemHttpResponse toResponse(MerchantRoleResult result);
}
