package com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.inventory.HomeDispatchLocationHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.inventory.application.model.read.GetHomeDispatchReadinessQuery;
import com.inventory.application.model.read.HomeDispatchReadinessResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetHomeDispatchReadinessHttpMapper {

    public abstract GetHomeDispatchReadinessQuery toQuery(String merchantId, String websiteSalesChannelId);

    public abstract HomeDispatchLocationHttpResponse toResponse(HomeDispatchReadinessResult result);
}
