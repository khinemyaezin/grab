package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.StorefrontResponse;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.ReactivateSellerStorefrontCommand;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontOutboundResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(config = CentralMapperConfig.class)
public abstract class ReactivateSellerStorefrontMapper {

    public abstract ReactivateSellerStorefrontCommand toCommand(String merchantId, String storefrontId);

    @Mapping(target = "sellerType", ignore = true)
    @Mapping(target = "merchantStatus", ignore = true)
    @Mapping(target = "salesChannelName", ignore = true)
    @Mapping(target = "currencyCode", ignore = true)
    @Mapping(target = "publicPath", source = "slug", qualifiedByName = "toPublicPath")
    public abstract StorefrontResponse toResponse(StorefrontOutboundResult result);

    @Named("toPublicPath")
    protected String toPublicPath(String slug) {
        if (slug == null || slug.isBlank()) {
            return null;
        }
        return "/s/" + slug;
    }
}
