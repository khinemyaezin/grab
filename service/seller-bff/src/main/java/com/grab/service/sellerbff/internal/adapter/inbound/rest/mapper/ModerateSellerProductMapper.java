package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductModerationResponse;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.ModerateSellerProductCommand;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductModerationOutboundResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ModerateSellerProductMapper {

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "productId", source = "productId")
    @Mapping(target = "action", source = "action")
    @Mapping(target = "reason", source = "reason")
    @Mapping(target = "targetStatus", source = "targetStatus")
    public abstract ModerateSellerProductCommand toCommand(
            String merchantId,
            String productId,
            String action,
            String reason,
            String targetStatus
    );

    public abstract ProductModerationResponse toResponse(ProductModerationOutboundResult result);
}
