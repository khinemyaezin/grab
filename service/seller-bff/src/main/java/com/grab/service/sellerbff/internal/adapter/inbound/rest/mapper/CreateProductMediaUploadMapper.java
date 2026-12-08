package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateProductMediaUploadRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductMediaUploadResponse;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.CreateProductMediaUploadCommand;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductMediaUploadOutboundResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CreateProductMediaUploadMapper {

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "productId", source = "productId")
    @Mapping(target = "filename", source = "request.filename")
    @Mapping(target = "contentType", source = "request.contentType")
    @Mapping(target = "sizeBytes", source = "request.sizeBytes")
    public abstract CreateProductMediaUploadCommand toCommand(
            String merchantId,
            String productId,
            CreateProductMediaUploadRequest request
    );

    public abstract ProductMediaUploadResponse toResponse(ProductMediaUploadOutboundResult result);
}
