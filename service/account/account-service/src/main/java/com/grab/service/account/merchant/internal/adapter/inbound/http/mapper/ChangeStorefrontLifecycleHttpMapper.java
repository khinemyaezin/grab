package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.merchant.StorefrontHttpResponse;
import com.merchant.application.model.write.ChangeStorefrontLifecycleCommand;
import com.merchant.application.model.write.StorefrontResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ChangeStorefrontLifecycleHttpMapper {

    public abstract ChangeStorefrontLifecycleCommand toCommand(
            String storefrontId,
            String merchantId,
            ChangeStorefrontLifecycleCommand.Action action,
            String reason
    );

    public abstract StorefrontHttpResponse toResponse(StorefrontResult result);
}
