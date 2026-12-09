package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.ReplaceProductDescriptionsRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ReplaceProductDescriptionsResponse;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.ReplaceProductDescriptionsCommand;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductDescriptionsOutboundResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ReplaceProductDescriptionsMapper {

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "productId", source = "productId")
    @Mapping(target = "descriptions", source = "request.descriptions")
    public abstract ReplaceProductDescriptionsCommand toCommand(
            String merchantId,
            String productId,
            ReplaceProductDescriptionsRequest request
    );

    public abstract ReplaceProductDescriptionsResponse toResponse(ProductDescriptionsOutboundResult result);
}
