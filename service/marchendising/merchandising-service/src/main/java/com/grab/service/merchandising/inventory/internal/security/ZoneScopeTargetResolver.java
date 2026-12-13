package com.grab.service.merchandising.inventory.internal.security;

import com.grab.security.core.scope.ScopeBinding;
import com.grab.security.core.scope.ScopeTargetResolution;
import com.grab.security.core.scope.ScopeTargetResolver;
import com.inventory.application.model.read.LocationView;
import com.inventory.application.model.read.ZoneView;
import com.inventory.application.port.outbound.LocationQueryPort;
import com.inventory.application.port.outbound.ZoneQueryPort;
import com.inventory.application.security.InventoryScopeManifest;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Component
public class ZoneScopeTargetResolver implements ScopeTargetResolver {

    public static final String RESOURCE_TYPE = "inventory.zone";

    private final ZoneQueryPort zoneQueryPort;
    private final LocationQueryPort locationQueryPort;

    public ZoneScopeTargetResolver(
            ZoneQueryPort zoneQueryPort,
            LocationQueryPort locationQueryPort
    ) {
        this.zoneQueryPort = Objects.requireNonNull(zoneQueryPort, "zoneQueryPort is required");
        this.locationQueryPort = Objects.requireNonNull(locationQueryPort, "locationQueryPort is required");
    }

    @Override
    public String resourceType() {
        return RESOURCE_TYPE;
    }

    @Override
    public ScopeTargetResolution resolve(String resourceId) {
        if (resourceId == null || resourceId.isBlank()) {
            return new ScopeTargetResolution.Unresolvable("Zone id must not be blank");
        }
        Optional<ZoneView> foundZone = zoneQueryPort.findById(resourceId);
        if (foundZone.isEmpty()) {
            return new ScopeTargetResolution.NotFound();
        }
        ZoneView zone = foundZone.get();
        String locationId = zone.locationId();
        if (isBlank(locationId)) {
            return new ScopeTargetResolution.Unresolvable("Zone locationId is missing");
        }
        Optional<LocationView> foundLocation = locationQueryPort.findById(locationId);
        if (foundLocation.isEmpty()) {
            return new ScopeTargetResolution.Unresolvable("Zone parent location is missing");
        }
        LocationView location = foundLocation.get();
        String locationUuid = location.uuid();
        String merchantId = location.merchantId();
        if (isBlank(locationUuid) || isBlank(merchantId)) {
            return new ScopeTargetResolution.Unresolvable("Zone location ownership identifiers are missing");
        }
        ScopeBinding locationBinding = new ScopeBinding(
                InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
                locationUuid
        );
        ScopeBinding merchantBinding = new ScopeBinding(
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                merchantId
        );
        return ScopeTargetResolution.Owned.of(locationBinding, merchantBinding);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
