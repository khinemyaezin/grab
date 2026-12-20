package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.RestoreSellerVariantCommand;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class RestoreSellerVariantMapper {

    public abstract RestoreSellerVariantCommand toCommand(String merchantId, String productId, String variantId);
}
