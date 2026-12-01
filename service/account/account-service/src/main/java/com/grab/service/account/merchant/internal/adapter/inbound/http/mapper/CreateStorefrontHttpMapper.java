package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.merchant.CreateStorefrontHttpRequest;
import com.grab.service.contract.http.account.merchant.StorefrontHttpResponse;
import com.merchant.application.model.write.CreateStorefrontCommand;
import com.merchant.application.model.write.StorefrontResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CreateStorefrontHttpMapper {

    public abstract CreateStorefrontCommand toCommand(CreateStorefrontHttpRequest request);

    public abstract StorefrontHttpResponse toResponse(StorefrontResult result);
}
