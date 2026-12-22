package com.inventory.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.inventory.application.model.write.EnsureHomeDispatchChannelRouteCommand;
import com.inventory.application.model.write.HomeDispatchResult;
import com.inventory.application.port.inbound.EnsureHomeDispatchChannelRouteUseCase;
import com.inventory.application.port.outbound.MerchantWebsiteChannelPort;
import com.inventory.domain.aggregate.ChannelFulfillmentRoute;
import com.inventory.domain.aggregate.Location;
import com.inventory.domain.enums.LocationType;
import com.inventory.domain.port.outbound.ChannelFulfillmentRouteRepository;
import com.inventory.domain.port.outbound.LocationRepository;

import java.util.Objects;
import java.util.Optional;

public class EnsureHomeDispatchChannelRouteService implements EnsureHomeDispatchChannelRouteUseCase {

    private final LocationRepository locationRepository;
    private final ChannelFulfillmentRouteRepository routeRepository;
    private final MerchantWebsiteChannelPort merchantWebsiteChannelPort;
    private final IdGenerator idGenerator;

    public EnsureHomeDispatchChannelRouteService(
            LocationRepository locationRepository,
            ChannelFulfillmentRouteRepository routeRepository,
            MerchantWebsiteChannelPort merchantWebsiteChannelPort,
            IdGenerator idGenerator
    ) {
        this.locationRepository = Objects.requireNonNull(locationRepository, "locationRepository");
        this.routeRepository = Objects.requireNonNull(routeRepository, "routeRepository");
        this.merchantWebsiteChannelPort = Objects.requireNonNull(merchantWebsiteChannelPort, "merchantWebsiteChannelPort");
        this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator");
    }

    @Override
    public HomeDispatchResult execute(EnsureHomeDispatchChannelRouteCommand command) {
        String merchantIdRaw = command.merchantId();
        String salesChannelIdRaw = command.salesChannelId();
        if (salesChannelIdRaw != null && !salesChannelIdRaw.isBlank()) {
            merchantWebsiteChannelPort.recordWebsiteChannel(merchantIdRaw, salesChannelIdRaw.trim());
        }
        Id merchantId = idGenerator.convertIdFrom(merchantIdRaw);
        Optional<Location> locationOpt = locationRepository.findByMerchantIdAndType(merchantId, LocationType.HOME_DISPATCH);
        if (locationOpt.isEmpty()) {
            return null;
        }
        Location location = locationOpt.get();
        if (salesChannelIdRaw == null || salesChannelIdRaw.isBlank()) {
            return new HomeDispatchResult(
                    location.getId().getValue(),
                    location.getCode(),
                    location.getName(),
                    location.isActive(),
                    false
            );
        }
        Id channelId = idGenerator.convertIdFrom(salesChannelIdRaw.trim());
        boolean alreadyExists = routeRepository.exists(location.getId(), channelId);
        if (!alreadyExists) {
            ChannelFulfillmentRoute route = ChannelFulfillmentRoute.link(location.getId(), channelId);
            routeRepository.save(route);
        }
        return new HomeDispatchResult(
                location.getId().getValue(),
                location.getCode(),
                location.getName(),
                location.isActive(),
                true
        );
    }
}
