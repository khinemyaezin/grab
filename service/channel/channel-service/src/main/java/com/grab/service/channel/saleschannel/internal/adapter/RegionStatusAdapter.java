package com.grab.service.channel.saleschannel.internal.adapter;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.id.Id;
import com.grab.service.channel.saleschannel.internal.config.SalesChannelTransactional;
import com.region.application.model.read.GetRegionQuery;
import com.region.application.model.read.RegionResult;
import com.saleschannel.application.port.outbound.RegionStatusPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

import java.util.Optional;

@Component
public class RegionStatusAdapter implements RegionStatusPort {

    private final QueryBus queryBus;

    public RegionStatusAdapter(@Qualifier("channelQueryBus") QueryBus queryBus) {
        this.queryBus = queryBus;
    }

    @Override
    @SalesChannelTransactional(propagation = Propagation.NOT_SUPPORTED)
    public boolean isActive(Id regionId) {
        if (regionId == null) {
            return false;
        }
        Optional<RegionResult> region = queryBus.dispatch(new GetRegionQuery(regionId.getValue()));
        return region.map(result -> "ACTIVE".equalsIgnoreCase(result.status())).orElse(false);
    }
}
