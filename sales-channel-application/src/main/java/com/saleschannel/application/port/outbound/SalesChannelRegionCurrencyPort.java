package com.saleschannel.application.port.outbound;

import com.grab.framework.id.Id;

import java.util.Optional;

public interface SalesChannelRegionCurrencyPort {

    Optional<RegionCurrency> findDefaultRegionCurrency(Id salesChannelId);

    record RegionCurrency(String regionName, String currencyCode) {
    }
}
