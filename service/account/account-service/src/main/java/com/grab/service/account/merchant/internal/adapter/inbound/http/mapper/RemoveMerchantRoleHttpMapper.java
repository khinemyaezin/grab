package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.merchant.application.model.write.RemoveMerchantRoleCommand;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class RemoveMerchantRoleHttpMapper {

    public abstract RemoveMerchantRoleCommand toCommand(
            String merchantId,
            String roleCode,
            String scopeKey,
            String scopeId
    );
}
