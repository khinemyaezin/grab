package com.grab.service.channel.saleschannel.internal.adapter;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.id.Id;
import com.grab.service.channel.saleschannel.internal.config.SalesChannelReadTransactional;
import com.region.application.model.read.GetRegionQuery;
import com.region.application.model.read.RegionResult;
import com.saleschannel.application.model.read.FindDefaultSalesChannelRegionQuery;
import com.saleschannel.application.port.outbound.SalesChannelRegionCurrencyPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

import java.util.Optional;

@Component("salesChannelRegionCurrencyAdapter")
public class SalesChannelRegionCurrencyAdapter implements SalesChannelRegionCurrencyPort {

    private final QueryBus queryBus;

    public SalesChannelRegionCurrencyAdapter(@Qualifier("channelQueryBus") QueryBus queryBus) {
        this.queryBus = queryBus;
    }

    @Override
    @SalesChannelReadTransactional(propagation = Propagation.NOT_SUPPORTED)
    public Optional<RegionCurrency> findDefaultRegionCurrency(Id salesChannelId) {
        if (salesChannelId == null) {
            return Optional.empty();
        }
        Optional<Id> regionIdOpt = queryBus.dispatch(new FindDefaultSalesChannelRegionQuery(salesChannelId));
        if (regionIdOpt == null || regionIdOpt.isEmpty()) {
            return Optional.empty();
        }
        Optional<RegionResult> regionOpt = queryBus.dispatch(new GetRegionQuery(regionIdOpt.get().getValue()));
        if (regionOpt == null || regionOpt.isEmpty()) {
            return Optional.empty();
        }
        RegionResult region = regionOpt.get();
        return Optional.of(new RegionCurrency(region.name(), region.currencyCode()));
    }
}
