package com.grab.service.sellerbff.internal.adapter.outbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.channel.region.RegionHttpResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerRegionOutboundPort.RegionOutboundResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class RegionHttpClientMapper {

    public abstract RegionOutboundResult toResult(RegionHttpResponse response);
}
