package com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.channel.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.channel.saleschannel.SalesChannelHttpResponse;
import com.saleschannel.application.model.read.FindWebsiteChannelByMerchantQuery;
import com.saleschannel.application.model.read.SalesChannelResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class FindWebsiteChannelHttpMapper {

    public abstract FindWebsiteChannelByMerchantQuery toQuery(String merchantId);

    public abstract SalesChannelHttpResponse toResponse(SalesChannelResult result);
}
