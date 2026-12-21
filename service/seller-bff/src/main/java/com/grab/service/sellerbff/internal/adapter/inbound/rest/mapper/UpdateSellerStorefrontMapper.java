package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateStorefrontRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.StorefrontResponse;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.UpdateSellerStorefrontCommand;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontOutboundResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = StorefrontPublicPathMapper.class)
public abstract class UpdateSellerStorefrontMapper {

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "storefrontId", source = "storefrontId")
    @Mapping(target = "name", source = "request.name")
    @Mapping(target = "slug", source = "request.slug")
    @Mapping(target = "bio", source = "request.bio")
    @Mapping(target = "logoStorageKey", source = "request.logoStorageKey")
    @Mapping(target = "bannerStorageKey", source = "request.bannerStorageKey")
    public abstract UpdateSellerStorefrontCommand toCommand(
            String merchantId,
            String storefrontId,
            UpdateStorefrontRequest request
    );

    @Mapping(target = "sellerType", ignore = true)
    @Mapping(target = "merchantStatus", ignore = true)
    @Mapping(target = "salesChannelName", ignore = true)
    @Mapping(target = "currencyCode", ignore = true)
    @Mapping(target = "publicPath", source = "slug", qualifiedByName = "toPublicPath")
    public abstract StorefrontResponse toResponse(StorefrontOutboundResult result);
}
