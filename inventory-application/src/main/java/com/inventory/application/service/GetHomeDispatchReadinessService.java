package com.inventory.application.service;

import com.inventory.application.model.read.GetHomeDispatchReadinessQuery;
import com.inventory.application.model.read.HomeDispatchReadinessResult;
import com.inventory.application.model.read.LocationView;
import com.inventory.application.port.inbound.GetHomeDispatchReadinessUseCase;
import com.inventory.application.port.outbound.LocationQueryPort;
import com.inventory.domain.enums.LocationType;

import java.util.Optional;

public class GetHomeDispatchReadinessService implements GetHomeDispatchReadinessUseCase {

    private final LocationQueryPort locationQueryPort;

    public GetHomeDispatchReadinessService(LocationQueryPort locationQueryPort) {
        this.locationQueryPort = locationQueryPort;
    }

    @Override
    public Optional<HomeDispatchReadinessResult> execute(GetHomeDispatchReadinessQuery query) {
        String merchantId = query.merchantId();
        Optional<LocationView> locationOpt = locationQueryPort.findByMerchantIdAndType(merchantId, LocationType.HOME_DISPATCH);
        if (locationOpt.isEmpty()) {
            return Optional.empty();
        }
        LocationView location = locationOpt.get();
        String locationId = location.uuid();
        String websiteChannelId = query.websiteSalesChannelId();
        boolean routed = false;
        if (websiteChannelId != null && !websiteChannelId.isBlank()) {
            routed = locationQueryPort.isRoutedToChannel(locationId, websiteChannelId);
        }
        HomeDispatchReadinessResult result = new HomeDispatchReadinessResult(
                locationId,
                location.code(),
                location.name(),
                location.active(),
                routed
        );
        return Optional.of(result);
    }
}
