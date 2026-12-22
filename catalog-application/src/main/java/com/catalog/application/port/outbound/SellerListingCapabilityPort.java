package com.catalog.application.port.outbound;

import com.catalog.domain.valueobject.ListingCapability;
import com.grab.framework.id.Id;

import java.util.Set;

public interface SellerListingCapabilityPort {
    Set<ListingCapability> findCapabilities(Id merchantId);
}
