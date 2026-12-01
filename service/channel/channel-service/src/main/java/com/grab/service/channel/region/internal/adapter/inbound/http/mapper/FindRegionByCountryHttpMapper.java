package com.grab.service.channel.region.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.channel.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.channel.region.RegionHttpResponse;
import com.region.application.model.read.FindRegionByCountryQuery;
import com.region.application.model.read.RegionResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class FindRegionByCountryHttpMapper {

    public FindRegionByCountryQuery toQuery(String countryCode) {
        return countryCode != null ? new FindRegionByCountryQuery(countryCode) : null;
    }

    public abstract RegionHttpResponse toResponse(RegionResult result);
}
