package com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.channel.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.channel.saleschannel.SalesChannelSliceHttpResponse;
import com.saleschannel.application.model.read.FindSalesChannelSliceQuery;
import com.saleschannel.application.model.read.FindSalesChannelSliceResult;
import com.saleschannel.application.model.read.ListEnabledSalesChannelRegionsQuery;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetSalesChannelSliceHttpMapper {

    public FindSalesChannelSliceQuery toQuery(String salesChannelId) {
        return salesChannelId != null ? new FindSalesChannelSliceQuery(salesChannelId) : null;
    }

    public abstract ListEnabledSalesChannelRegionsQuery toRegionsQuery(String salesChannelId);

    @Mapping(target = "channelType", source = "type")
    public abstract SalesChannelSliceHttpResponse toResponse(FindSalesChannelSliceResult result);
}
