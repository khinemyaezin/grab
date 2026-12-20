package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.service.contract.http.account.merchant.MerchantHttpResponse;
import com.grab.service.contract.http.account.merchant.StartMerchantHttpRequest;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.framework.mapper.IdMapper;
import com.merchant.application.model.write.MerchantAccountResult;
import com.merchant.application.model.write.StartMerchantApplicationCommand;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class StartMerchantApplicationHttpMapper {

    @Mapping(target = "type", source = "businessType")
    public abstract StartMerchantApplicationCommand toCommand(StartMerchantHttpRequest request);

    @Mapping(target = "businessType", source = "type")
    public abstract MerchantHttpResponse toResponse(MerchantAccountResult result);
}
