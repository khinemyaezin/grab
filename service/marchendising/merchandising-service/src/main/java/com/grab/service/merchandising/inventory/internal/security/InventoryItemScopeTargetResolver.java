package com.grab.service.merchandising.inventory.internal.security;

import com.grab.security.core.scope.ScopeBinding;
import com.grab.security.core.scope.ScopeTargetResolution;
import com.grab.security.core.scope.ScopeTargetResolver;
import com.inventory.application.model.read.InventoryItemView;
import com.inventory.application.port.outbound.InventoryQueryPort;
import com.inventory.application.security.InventoryScopeManifest;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Component
public class InventoryItemScopeTargetResolver implements ScopeTargetResolver {

    public static final String RESOURCE_TYPE = "inventory.item";

    private final InventoryQueryPort inventoryQueryPort;

    public InventoryItemScopeTargetResolver(InventoryQueryPort inventoryQueryPort) {
        this.inventoryQueryPort = Objects.requireNonNull(inventoryQueryPort, "inventoryQueryPort is required");
    }

    @Override
    public String resourceType() {
        return RESOURCE_TYPE;
    }

    @Override
    public ScopeTargetResolution resolve(String resourceId) {
        if (resourceId == null || resourceId.isBlank()) {
            return new ScopeTargetResolution.Unresolvable("Inventory item id must not be blank");
        }
        Optional<InventoryItemView> found = inventoryQueryPort.findById(resourceId);
        if (found.isEmpty()) {
            return new ScopeTargetResolution.NotFound();
        }
        InventoryItemView item = found.get();
        String merchantId = item.merchantId();
        if (isBlank(merchantId)) {
            return new ScopeTargetResolution.Unresolvable("Inventory item merchantId is missing");
        }
        String locationId = item.locationId();
        ScopeBinding merchantBinding = new ScopeBinding(
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                merchantId
        );
        if (!isBlank(locationId)) {
            ScopeBinding locationBinding = new ScopeBinding(
                    InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
                    locationId
            );
            return ScopeTargetResolution.Owned.of(locationBinding, merchantBinding);
        }
        return ScopeTargetResolution.Owned.of(merchantBinding);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
