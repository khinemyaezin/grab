package com.grab.service.channel.saleschannel.internal.adapter;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.channel.saleschannel.internal.config.SalesChannelTransactional;
import com.region.application.model.read.GetRegionQuery;
import com.region.application.model.read.RegionResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

import java.util.Optional;

@Component
public class RegionCurrencyLookup {

    private final QueryBus queryBus;

    public RegionCurrencyLookup(@Qualifier("channelQueryBus") QueryBus queryBus) {
        this.queryBus = queryBus;
    }

    @SalesChannelTransactional(propagation = Propagation.NOT_SUPPORTED)
    public Optional<String> findCurrencyCode(String regionId) {
        if (regionId == null || regionId.isBlank()) {
            return Optional.empty();
        }
        GetRegionQuery query = new GetRegionQuery(regionId);
        Optional<RegionResult> regionOpt = queryBus.dispatch(query);
        if (regionOpt == null || regionOpt.isEmpty()) {
            return Optional.empty();
        }
        RegionResult region = regionOpt.get();
        String currencyCode = region.currencyCode();
        return Optional.ofNullable(currencyCode);
    }
}
