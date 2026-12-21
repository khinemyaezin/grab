package com.saleschannel.application.service;

import com.grab.framework.id.Id;
import com.saleschannel.application.port.inbound.FindDefaultSalesChannelRegionsUseCase;
import com.saleschannel.application.port.outbound.ChannelRegionLookupPort;
import lombok.RequiredArgsConstructor;

import java.util.Collection;
import java.util.Map;

@RequiredArgsConstructor
public class FindDefaultSalesChannelRegionsService implements FindDefaultSalesChannelRegionsUseCase {

    private final ChannelRegionLookupPort channelRegionLookupPort;

    @Override
    public Map<Id, Id> execute(Collection<Id> salesChannelIds) {
        if (salesChannelIds == null || salesChannelIds.isEmpty()) {
            return Map.of();
        }
        return channelRegionLookupPort.findDefaultRegions(salesChannelIds);
    }
}
