package com.grab.service.channel.region.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.channel.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.channel.region.RegionHttpResponse;
import com.region.application.model.read.GetRegionQuery;
import com.region.application.model.read.RegionResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetRegionHttpMapper {

    public GetRegionQuery toQuery(String regionId) {
        return regionId != null ? new GetRegionQuery(regionId) : null;
    }

    public abstract RegionHttpResponse toResponse(RegionResult result);
}
