package com.saleschannel.application.port.outbound;

import com.grab.framework.id.Id;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public interface SalesChannelRegionCurrencyPort {

    Optional<RegionCurrency> findDefaultRegionCurrency(Id salesChannelId);

    default Map<Id, RegionCurrency> findDefaultRegionCurrencies(Collection<Id> salesChannelIds) {
        if (salesChannelIds == null || salesChannelIds.isEmpty()) {
            return Map.of();
        }
        Map<Id, RegionCurrency> result = new LinkedHashMap<>();
        for (Id salesChannelId : salesChannelIds) {
            if (salesChannelId != null) {
                findDefaultRegionCurrency(salesChannelId).ifPresent(currency -> result.put(salesChannelId, currency));
            }
        }
        return result;
    }

    record RegionCurrency(String regionName, String currencyCode) {
    }
}
