package com.grab.service.channel.discovery.internal.adapter.outbound;

import com.grab.discovery.application.port.outbound.RegionContextPort;
import com.grab.discovery.application.port.outbound.SalesChannelPublishableKeyPort;
import com.grab.discovery.application.port.outbound.SalesChannelQueryPort;
import com.grab.discovery.application.port.outbound.SalesChannelRegionPort;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.service.channel.discovery.internal.config.DiscoveryReadTransactional;
import com.region.application.model.read.FindRegionByCountryQuery;
import com.region.application.model.read.GetRegionQuery;
import com.region.application.model.read.RegionResult;
import com.saleschannel.application.model.read.FindDefaultSalesChannelRegionQuery;
import com.saleschannel.application.model.read.FindSalesChannelSliceQuery;
import com.saleschannel.application.model.read.FindSalesChannelSliceResult;
import com.saleschannel.application.model.read.ResolvePublishableKeyQuery;
import com.saleschannel.application.model.read.ResolvedPublishableKeyView;
import com.saleschannel.application.model.read.ServesSalesChannelRegionQuery;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

import java.util.Optional;

@Component
@DiscoveryReadTransactional(propagation = Propagation.NOT_SUPPORTED)
public class LocalDiscoveryContextAdapter
        implements RegionContextPort, SalesChannelPublishableKeyPort, SalesChannelQueryPort, SalesChannelRegionPort {

    private final QueryBus queries;
    private final IdGenerator ids;

    public LocalDiscoveryContextAdapter(
            @Qualifier("channelQueryBus") QueryBus queries,
            IdGenerator ids) {
        this.queries = queries;
        this.ids = ids;
    }

    @Override
    public Optional<RegionView> findByCountry(String countryCode) {
        if (countryCode == null || countryCode.isBlank()) {
            return Optional.empty();
        }
        Optional<RegionResult> result = queries.dispatch(new FindRegionByCountryQuery(countryCode));
        return result.flatMap(this::toRegionView);
    }

    @Override
    public Optional<RegionView> findById(Id regionId) {
        if (regionId == null) {
            return Optional.empty();
        }
        Optional<RegionResult> result = queries.dispatch(new GetRegionQuery(regionId.getValue()));
        return result.flatMap(this::toRegionView);
    }

    @Override
    public Optional<ResolvedChannel> resolve(String rawToken) {
        Optional<ResolvedPublishableKeyView> result = queries.dispatch(new ResolvePublishableKeyQuery(rawToken));
        return result
                .filter(ResolvedPublishableKeyView::keyActive)
                .map(key -> new ResolvedChannel(key.salesChannelId(), key.channelEnabled()));
    }

    @Override
    public boolean isEnabled(Id salesChannelId) {
        if (salesChannelId == null) {
            return false;
        }
        Optional<FindSalesChannelSliceResult> slice = queries.dispatch(
                new FindSalesChannelSliceQuery(salesChannelId.getValue()));
        return slice.map(FindSalesChannelSliceResult::enabled).orElse(false);
    }

    @Override
    public Optional<Id> findDefaultRegion(Id salesChannelId) {
        return queries.dispatch(new FindDefaultSalesChannelRegionQuery(salesChannelId));
    }

    @Override
    public boolean servesRegion(Id salesChannelId, Id regionId) {
        return queries.dispatch(new ServesSalesChannelRegionQuery(salesChannelId, regionId));
    }

    private Optional<RegionView> toRegionView(RegionResult result) {
        if (result == null) {
            return Optional.empty();
        }
        Id regionId = ids.convertIdFrom(result.regionId());
        return Optional.of(new RegionView(regionId, result.currencyCode(), "ACTIVE".equalsIgnoreCase(result.status())));
    }
}
