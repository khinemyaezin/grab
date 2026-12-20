package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.RemoveRoleCommand;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class RemoveSellerRoleMapper {

    public RemoveRoleCommand toCommand(String merchantId, String roleCode, String scopeKey, String scopeId) {
        return new RemoveRoleCommand(merchantId, roleCode, scopeKey, scopeId);
    }
}
