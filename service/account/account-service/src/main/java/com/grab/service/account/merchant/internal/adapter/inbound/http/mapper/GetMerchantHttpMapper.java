package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.service.contract.http.account.merchant.MerchantHttpResponse;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.framework.mapper.IdMapper;
import com.merchant.application.model.read.GetMerchantQuery;
import com.merchant.application.model.write.MerchantAccountResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetMerchantHttpMapper {

    public abstract GetMerchantQuery toQuery(String merchantId, String actorId, boolean reviewerAccess, boolean scopedAccess);

    @Mapping(target = "businessType", source = "type")
    public abstract MerchantHttpResponse toResponse(MerchantAccountResult result);
}
