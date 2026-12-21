package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.merchant.CreateStorefrontMediaUploadHttpRequest;
import com.grab.service.contract.http.account.merchant.StorefrontMediaUploadHttpResponse;
import com.merchant.application.model.write.CreateStorefrontMediaUploadCommand;
import com.merchant.application.model.write.StorefrontMediaUploadResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CreateStorefrontMediaUploadHttpMapper {

    @Mapping(target = "merchantId", source = "merchantId")
    @Mapping(target = "storefrontId", source = "storefrontId")
    @Mapping(target = "mediaType", source = "request.mediaType")
    @Mapping(target = "filename", source = "request.filename")
    @Mapping(target = "contentType", source = "request.contentType")
    @Mapping(target = "sizeBytes", source = "request.sizeBytes")
    public abstract CreateStorefrontMediaUploadCommand toCommand(
            String merchantId,
            String storefrontId,
            CreateStorefrontMediaUploadHttpRequest request
    );

    public abstract StorefrontMediaUploadHttpResponse toResponse(StorefrontMediaUploadResult result);
}
