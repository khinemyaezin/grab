package com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.channel.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.channel.saleschannel.SalesChannelHttpResponse;
import com.saleschannel.application.model.read.ListSalesChannelsQuery;
import com.saleschannel.application.model.read.SalesChannelResult;
import org.mapstruct.Mapper;
import org.springframework.data.domain.PageRequest;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ListSalesChannelsHttpMapper {

    public ListSalesChannelsQuery toQuery(String merchantId, int page, int size) {
        return new ListSalesChannelsQuery(merchantId, PageRequest.of(page, size));
    }

    public abstract SalesChannelHttpResponse toResponse(SalesChannelResult result);
}
