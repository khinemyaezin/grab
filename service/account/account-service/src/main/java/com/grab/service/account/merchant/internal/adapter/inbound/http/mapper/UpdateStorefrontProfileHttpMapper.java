package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.merchant.StorefrontHttpResponse;
import com.grab.service.contract.http.account.merchant.UpdateStorefrontHttpRequest;
import com.merchant.application.model.write.StorefrontResult;
import com.merchant.application.model.write.UpdateStorefrontProfileCommand;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class UpdateStorefrontProfileHttpMapper {

    public abstract UpdateStorefrontProfileCommand toCommand(
            String storefrontId,
            String merchantId,
            UpdateStorefrontHttpRequest request
    );

    public abstract StorefrontHttpResponse toResponse(StorefrontResult result);
}
