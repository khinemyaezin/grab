package com.grab.service.merchandising.inventory.internal.security;

import com.grab.security.core.scope.ScopeBinding;
import com.grab.security.core.scope.ScopeTargetResolution;
import com.grab.security.core.scope.ScopeTargetResolver;
import com.inventory.application.model.read.LocationView;
import com.inventory.application.port.outbound.LocationQueryPort;
import com.inventory.application.security.InventoryScopeManifest;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Component
public class LocationScopeTargetResolver implements ScopeTargetResolver {

    public static final String RESOURCE_TYPE = "inventory.location";

    private final LocationQueryPort locationQueryPort;

    public LocationScopeTargetResolver(LocationQueryPort locationQueryPort) {
        this.locationQueryPort = Objects.requireNonNull(locationQueryPort, "locationQueryPort is required");
    }

    @Override
    public String resourceType() {
        return RESOURCE_TYPE;
    }

    @Override
    public ScopeTargetResolution resolve(String resourceId) {
        if (resourceId == null || resourceId.isBlank()) {
            return new ScopeTargetResolution.Unresolvable("Location id must not be blank");
        }
        Optional<LocationView> found = locationQueryPort.findById(resourceId);
        if (found.isEmpty()) {
            return new ScopeTargetResolution.NotFound();
        }
        LocationView location = found.get();
        String locationUuid = location.uuid();
        String merchantId = location.merchantId();
        if (isBlank(locationUuid) || isBlank(merchantId)) {
            return new ScopeTargetResolution.Unresolvable("Location ownership identifiers are missing");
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
