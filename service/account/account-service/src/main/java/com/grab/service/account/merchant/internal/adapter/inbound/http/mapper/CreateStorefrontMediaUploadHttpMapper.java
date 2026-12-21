package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.merchant.CreateStorefrontMediaUploadHttpRequest;
import com.grab.service.contract.http.account.merchant.StorefrontMediaUploadHttpResponse;
import com.merchant.application.model.write.CreateStorefrontMediaUploadCommand;
import com.merchant.application.model.write.StorefrontMediaUploadResult;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.valueobject.StorefrontMediaType;
import org.mapstruct.Mapper;

import java.util.Locale;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CreateStorefrontMediaUploadHttpMapper {

    public abstract CreateStorefrontMediaUploadCommand toCommand(
            String merchantId,
            String storefrontId,
            CreateStorefrontMediaUploadHttpRequest request
    );

    public abstract StorefrontMediaUploadHttpResponse toResponse(StorefrontMediaUploadResult result);

    protected StorefrontMediaType toMediaType(String value) {
        if (value == null || value.isBlank()) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvalidStorefrontMedia("mediaType is required"),
                    "mediaType is required"
            );
        }
        try {
            return StorefrontMediaType.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvalidStorefrontMedia("Unsupported mediaType: " + value),
                    "Unsupported mediaType: " + value
            );
        }
    }
}
