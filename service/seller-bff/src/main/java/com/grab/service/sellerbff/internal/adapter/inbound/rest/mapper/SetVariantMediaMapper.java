package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.BatchVariantImagesRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.BatchVariantImagesResponse;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.SetVariantMediaCommand;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.SetVariantMediaOutboundResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class SetVariantMediaMapper {

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "productId", source = "productId")
    @Mapping(target = "variantId", source = "variantId")
    @Mapping(target = "mediaIds", source = "request.mediaIds")
    @Mapping(target = "thumbnailMediaId", source = "request.thumbnailMediaId")
    public abstract SetVariantMediaCommand toCommand(
            String merchantId,
            String productId,
            String variantId,
            BatchVariantImagesRequest request
    );

    public abstract BatchVariantImagesResponse toResponse(SetVariantMediaOutboundResult result);
}
