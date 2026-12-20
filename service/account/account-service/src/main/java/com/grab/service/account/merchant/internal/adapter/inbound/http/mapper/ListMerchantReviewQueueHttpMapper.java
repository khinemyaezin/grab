package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.service.contract.http.account.merchant.MerchantHttpResponse;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.framework.mapper.IdMapper;
import com.merchant.application.model.read.ListMerchantReviewQueueQuery;
import com.merchant.application.model.write.MerchantAccountResult;
import com.merchant.domain.enums.MerchantStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ListMerchantReviewQueueHttpMapper {

    public ListMerchantReviewQueueQuery toQuery(String status) {
        return new ListMerchantReviewQueueQuery(status != null ? MerchantStatus.valueOf(status) : null);
    }

    @Mapping(target = "businessType", source = "type")
    public abstract MerchantHttpResponse toResponse(MerchantAccountResult result);
}
