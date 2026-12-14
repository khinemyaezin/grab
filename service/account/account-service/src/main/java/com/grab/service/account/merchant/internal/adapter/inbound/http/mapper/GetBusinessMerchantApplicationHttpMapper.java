package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.merchant.BusinessMerchantApplicationHttpResponse;
import com.merchant.application.model.read.GetBusinessMerchantApplicationQuery;
import com.merchant.application.model.read.GetBusinessMerchantApplicationResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetBusinessMerchantApplicationHttpMapper {

    public abstract GetBusinessMerchantApplicationQuery toQuery(String applicantUserId);

    public abstract BusinessMerchantApplicationHttpResponse toResponse(GetBusinessMerchantApplicationResult result);
}
