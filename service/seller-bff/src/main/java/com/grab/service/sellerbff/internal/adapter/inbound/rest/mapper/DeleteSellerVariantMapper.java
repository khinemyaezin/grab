package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.DeleteSellerVariantCommand;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class DeleteSellerVariantMapper {

    public abstract DeleteSellerVariantCommand toCommand(String merchantId, String productId, String variantId);
}
