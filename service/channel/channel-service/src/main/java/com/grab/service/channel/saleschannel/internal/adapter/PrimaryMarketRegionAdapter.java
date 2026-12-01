package com.grab.service.channel.saleschannel.internal.adapter;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.service.channel.saleschannel.internal.config.SalesChannelTransactional;
import com.region.application.model.read.FindRegionByCountryQuery;
import com.region.application.model.read.RegionResult;
import com.saleschannel.application.port.outbound.PrimaryMarketRegionPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

import java.util.Optional;

@Component("salesChannelPrimaryMarketRegionAdapter")
public class PrimaryMarketRegionAdapter implements PrimaryMarketRegionPort {

    private final QueryBus queryBus;
    private final IdGenerator idGenerator;

    public PrimaryMarketRegionAdapter(
            @Qualifier("channelQueryBus") QueryBus queryBus,
            IdGenerator idGenerator) {
        this.queryBus = queryBus;
        this.idGenerator = idGenerator;
    }

    @Override
    @SalesChannelTransactional(propagation = Propagation.NOT_SUPPORTED)
    public Optional<Id> findActiveRegionByCountry(String countryCode) {
        if (countryCode == null || countryCode.isBlank()) {
            return Optional.empty();
        }
        Optional<RegionResult> region = queryBus.dispatch(new FindRegionByCountryQuery(countryCode));
        return region
                .filter(result -> "ACTIVE".equalsIgnoreCase(result.status()))
                .map(result -> idGenerator.convertIdFrom(result.regionId()));
    }
}
