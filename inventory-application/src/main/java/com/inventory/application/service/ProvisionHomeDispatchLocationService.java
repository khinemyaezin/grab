package com.inventory.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.inventory.application.model.write.HomeDispatchResult;
import com.inventory.application.model.write.ProvisionHomeDispatchLocationCommand;
import com.inventory.application.port.inbound.ProvisionHomeDispatchLocationUseCase;
import com.inventory.application.port.outbound.MerchantWebsiteChannelPort;
import com.inventory.domain.aggregate.ChannelFulfillmentRoute;
import com.inventory.domain.aggregate.Location;
import com.inventory.domain.enums.LocationType;
import com.inventory.domain.port.outbound.ChannelFulfillmentRouteRepository;
import com.inventory.domain.port.outbound.LocationRepository;
import com.inventory.domain.valueobject.Address;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public class ProvisionHomeDispatchLocationService implements ProvisionHomeDispatchLocationUseCase {

    private static final String CODE_PREFIX = "HOME-DISPATCH-";

    private final LocationRepository locationRepository;
    private final ChannelFulfillmentRouteRepository routeRepository;
    private final MerchantWebsiteChannelPort merchantWebsiteChannelPort;
    private final IdGenerator idGenerator;

    public ProvisionHomeDispatchLocationService(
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
    public HomeDispatchResult execute(ProvisionHomeDispatchLocationCommand command) {
        String merchantIdRaw = command.merchantId();
        Id merchantId = idGenerator.convertIdFrom(merchantIdRaw);
        Optional<Location> existingOpt = locationRepository.findByMerchantIdAndType(merchantId, LocationType.HOME_DISPATCH);
        Location location;
        if (existingOpt.isPresent()) {
            location = existingOpt.get();
        } else {
            String code = buildLocationCode(merchantIdRaw);
            Address address = buildNormalizedAddress(command);
            Id locationId = idGenerator.generateId();
            Location candidate = Location.createHomeDispatch(locationId, merchantId, code, address);
            location = locationRepository.save(candidate);
        }
        String locationIdValue = location.getId().getValue();
        String explicitChannelId = trimToNull(command.websiteSalesChannelId());
        if (explicitChannelId != null) {
            merchantWebsiteChannelPort.recordWebsiteChannel(merchantIdRaw, explicitChannelId);
        }
        String channelId = explicitChannelId != null
                ? explicitChannelId
                : merchantWebsiteChannelPort.findWebsiteChannelId(merchantIdRaw).orElse(null);
        boolean routed = false;
        if (channelId != null) {
            Id channelIdObj = idGenerator.convertIdFrom(channelId);
            if (!routeRepository.exists(location.getId(), channelIdObj)) {
                routeRepository.save(ChannelFulfillmentRoute.link(location.getId(), channelIdObj));
            }
            routed = true;
        } else {
            routed = false;
        }
        return new HomeDispatchResult(
                locationIdValue,
                location.getCode(),
                location.getName(),
                location.isActive(),
                routed
        );
    }

    private String buildLocationCode(String merchantId) {
        String compact = merchantId.replace("-", "").toUpperCase(Locale.ROOT);
        int maxSuffixLength = Math.min(compact.length(), 16);
        String suffix = compact.substring(0, maxSuffixLength);
        String candidate = CODE_PREFIX + suffix;
        if (!locationRepository.existsByCode(candidate)) {
            return candidate;
        }
        String randomSuffix = idGenerator.generateId().getValue().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
        return CODE_PREFIX + randomSuffix;
    }

    private Address buildNormalizedAddress(ProvisionHomeDispatchLocationCommand command) {
        String line1 = trimToNull(command.addressLine1());
        String line2 = trimToNull(command.addressLine2());
        String city = trimToNull(command.addressCity());
        String state = trimToNull(command.addressRegion());
        String postalCode = trimToNull(command.addressPostalCode());
        String rawCountry = trimToNull(command.addressCountryCode());
        String country = rawCountry == null ? "US" : rawCountry.toUpperCase(Locale.ROOT);
        return new Address(line1, line2, city, state, postalCode, country);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
