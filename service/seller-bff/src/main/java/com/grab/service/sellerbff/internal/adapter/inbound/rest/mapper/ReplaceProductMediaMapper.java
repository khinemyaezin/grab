package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.ReplaceProductMediaRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ReplaceProductMediaResponse;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.ReplaceProductMediaCommand;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductMediaOutboundResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ReplaceProductMediaMapper {

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "productId", source = "productId")
    @Mapping(target = "medias", source = "request.medias")
    public abstract ReplaceProductMediaCommand toCommand(
            String merchantId,
            String productId,
            ReplaceProductMediaRequest request
    );

    public abstract ReplaceProductMediaResponse toResponse(ProductMediaOutboundResult result);
}
