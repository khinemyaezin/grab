package com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.channel.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.channel.saleschannel.SalesChannelHttpResponse;
import com.saleschannel.application.model.read.GetSalesChannelQuery;
import com.saleschannel.application.model.read.SalesChannelResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetSalesChannelHttpMapper {

    public GetSalesChannelQuery toQuery(String salesChannelId, String merchantId) {
        return new GetSalesChannelQuery(salesChannelId, merchantId);
    }

    public abstract SalesChannelHttpResponse toResponse(SalesChannelResult result);
}
