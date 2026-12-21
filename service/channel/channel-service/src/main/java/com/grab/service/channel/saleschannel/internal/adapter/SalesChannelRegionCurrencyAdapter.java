package com.grab.service.channel.saleschannel.internal.adapter;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.id.Id;
import com.grab.service.channel.saleschannel.internal.config.SalesChannelReadTransactional;
import com.region.application.model.read.FindRegionsByIdsQuery;
import com.region.application.model.read.GetRegionQuery;
import com.region.application.model.read.RegionResult;
import com.saleschannel.application.model.read.FindDefaultSalesChannelRegionQuery;
import com.saleschannel.application.model.read.FindDefaultSalesChannelRegionsQuery;
import com.saleschannel.application.port.outbound.SalesChannelRegionCurrencyPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
        if (regionIdOpt.isEmpty()) {
            return Optional.empty();
        }
        Optional<RegionResult> regionOpt = queryBus.dispatch(new GetRegionQuery(regionIdOpt.get().getValue()));
        if (regionOpt.isEmpty()) {
            return Optional.empty();
        }
        RegionResult region = regionOpt.get();
        return Optional.of(new RegionCurrency(region.name(), region.currencyCode()));
    }

    @Override
    @SalesChannelReadTransactional(propagation = Propagation.NOT_SUPPORTED)
    public Map<Id, RegionCurrency> findDefaultRegionCurrencies(Collection<Id> salesChannelIds) {
        if (salesChannelIds == null || salesChannelIds.isEmpty()) {
            return Map.of();
        }
        Map<Id, Id> defaultRegionsByChannel =
                queryBus.dispatch(new FindDefaultSalesChannelRegionsQuery(salesChannelIds));
        if (defaultRegionsByChannel == null || defaultRegionsByChannel.isEmpty()) {
            return Map.of();
        }
        List<String> regionIds = defaultRegionsByChannel.values().stream()
                .map(Id::getValue)
                .distinct()
                .toList();
        List<RegionResult> regions = queryBus.dispatch(new FindRegionsByIdsQuery(regionIds));
        if (regions == null || regions.isEmpty()) {
            return Map.of();
        }
        Map<String, RegionCurrency> currenciesByRegionId = new HashMap<>();
        for (RegionResult region : regions) {
            currenciesByRegionId.put(region.regionId(), new RegionCurrency(region.name(), region.currencyCode()));
        }
        Map<Id, RegionCurrency> result = new LinkedHashMap<>();
        for (Map.Entry<Id, Id> entry : defaultRegionsByChannel.entrySet()) {
            RegionCurrency currency = currenciesByRegionId.get(entry.getValue().getValue());
            if (currency != null) {
                result.put(entry.getKey(), currency);
            }
        }
        return result;
    }
}
