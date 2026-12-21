package com.saleschannel.application.port.outbound;

import com.grab.framework.id.Id;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ChannelRegionLookupPort {
    boolean servesRegion(Id salesChannelId, Id regionId);

    Optional<Id> findDefaultRegion(Id salesChannelId);

    default Map<Id, Id> findDefaultRegions(Collection<Id> salesChannelIds) {
        if (salesChannelIds == null || salesChannelIds.isEmpty()) {
            return Map.of();
        }
        Map<Id, Id> result = new LinkedHashMap<>();
        for (Id salesChannelId : salesChannelIds) {
            if (salesChannelId != null) {
                findDefaultRegion(salesChannelId).ifPresent(regionId -> result.put(salesChannelId, regionId));
            }
        }
        return result;
    }

    List<Id> findEnabledRegions(Id salesChannelId);
}
