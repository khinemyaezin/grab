package com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.inventory.EnsureHomeDispatchHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.HomeDispatchLocationHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.inventory.application.model.write.EnsureHomeDispatchChannelRouteCommand;
import com.inventory.application.model.write.HomeDispatchResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class EnsureHomeDispatchRouteHttpMapper {

    @Mapping(source = "websiteSalesChannelId", target = "salesChannelId")
    public abstract EnsureHomeDispatchChannelRouteCommand toCommand(EnsureHomeDispatchHttpRequest request);

    @Mapping(source = "routedToChannel", target = "routedToWebsite")
    public abstract HomeDispatchLocationHttpResponse toResponse(HomeDispatchResult result);
}
