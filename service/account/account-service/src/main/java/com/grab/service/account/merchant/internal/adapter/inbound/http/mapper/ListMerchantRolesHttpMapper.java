package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.RoleItemHttpResponse;
import com.merchant.application.model.read.ListMerchantRolesQuery;
import com.merchant.application.model.write.MerchantRoleResult;
import org.mapstruct.Mapper;
import org.springframework.data.domain.Pageable;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ListMerchantRolesHttpMapper {

    public abstract ListMerchantRolesQuery toQuery(
            String merchantId,
            String name,
            String code,
            String kind,
            Boolean active,
            Boolean assignable,
            String authorityCode,
            Pageable pageable,
            String scopeKey,
            String scopeId
    );

    public abstract RoleItemHttpResponse toResponse(MerchantRoleResult result);
}
