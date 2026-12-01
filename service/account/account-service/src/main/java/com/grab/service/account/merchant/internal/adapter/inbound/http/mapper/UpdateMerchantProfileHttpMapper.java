package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.service.contract.http.account.merchant.MerchantHttpResponse;
import com.grab.service.contract.http.account.merchant.UpdateMerchantProfileHttpRequest;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.framework.mapper.IdMapper;
import com.merchant.application.model.write.MerchantAccountResult;
import com.merchant.application.model.write.UpdateMerchantProfileCommand;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class UpdateMerchantProfileHttpMapper {

    @Mapping(target = "merchantId", source = "merchantId")
    public abstract UpdateMerchantProfileCommand toCommand(String merchantId, UpdateMerchantProfileHttpRequest request);

    @Mapping(target = "businessType", source = "type")
    public abstract MerchantHttpResponse toResponse(MerchantAccountResult result);
}
