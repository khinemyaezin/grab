package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.AssignableAuthorityHttpResponse;
import com.merchant.application.model.read.AssignableMerchantAuthorityResult;
import com.merchant.application.model.read.ListAssignableMerchantAuthoritiesQuery;
import org.mapstruct.Mapper;

import java.util.Set;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ListAssignableMerchantAuthoritiesHttpMapper {

    public abstract ListAssignableMerchantAuthoritiesQuery toQuery(
            String merchantId,
            Set<String> actorAuthorities
    );

    public abstract AssignableAuthorityHttpResponse toResponse(AssignableMerchantAuthorityResult result);
}
