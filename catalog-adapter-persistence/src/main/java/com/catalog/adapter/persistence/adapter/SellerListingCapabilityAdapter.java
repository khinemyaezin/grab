package com.catalog.adapter.persistence.adapter;

import com.catalog.adapter.persistence.repository.CatalogMerchantAvailabilityJpaRepository;
import com.catalog.application.port.outbound.SellerListingCapabilityPort;
import com.catalog.domain.valueobject.ListingCapability;
import com.grab.framework.id.Id;
import lombok.RequiredArgsConstructor;

import java.util.EnumSet;
import java.util.Set;

@RequiredArgsConstructor
public class SellerListingCapabilityAdapter implements SellerListingCapabilityPort {

    private static final String C2C_SELLER_TYPE = "C2C_SELLER";
    private static final Set<ListingCapability> OPEN_ONLY = EnumSet.of(ListingCapability.OPEN_CATEGORY_LISTING);
    private static final Set<ListingCapability> ALL_CAPABILITIES = EnumSet.allOf(ListingCapability.class);

    private final CatalogMerchantAvailabilityJpaRepository availability;

    @Override
    public Set<ListingCapability> findCapabilities(Id merchantId) {
        if (merchantId == null || merchantId.getValue() == null || merchantId.getValue().isBlank()) {
            return ALL_CAPABILITIES;
        }
        return availability.findByMerchantId(merchantId.getValue())
                .map(entity -> mapCapabilities(entity.getMerchantType()))
                .orElse(ALL_CAPABILITIES);
    }

    private static Set<ListingCapability> mapCapabilities(String merchantType) {
        if (merchantType != null && C2C_SELLER_TYPE.equalsIgnoreCase(merchantType.trim())) {
            return OPEN_ONLY;
        }
        return ALL_CAPABILITIES;
    }
}
