package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateStorefrontMediaUploadRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.StorefrontMediaUploadResponse;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.CreateSellerStorefrontMediaUploadCommand;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontMediaUploadOutboundResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class)
public abstract class CreateSellerStorefrontMediaUploadMapper {

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "storefrontId", source = "storefrontId")
    @Mapping(target = "mediaType", source = "request.mediaType")
    @Mapping(target = "filename", source = "request.filename")
    @Mapping(target = "contentType", source = "request.contentType")
    @Mapping(target = "sizeBytes", source = "request.sizeBytes")
    public abstract CreateSellerStorefrontMediaUploadCommand toCommand(
            String merchantId,
            String storefrontId,
            CreateStorefrontMediaUploadRequest request
    );

    public abstract StorefrontMediaUploadResponse toResponse(StorefrontMediaUploadOutboundResult result);
}
