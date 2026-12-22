package com.catalog.adapter.persistence.adapter;

import com.catalog.adapter.persistence.entity.CatalogMerchantAvailabilityEntity;
import com.catalog.adapter.persistence.repository.CatalogMerchantAvailabilityJpaRepository;
import com.catalog.domain.valueobject.ListingCapability;
import com.grab.framework.id.impl.CommonId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SellerListingCapabilityAdapterTest {

    @Mock
    private CatalogMerchantAvailabilityJpaRepository availabilityRepository;

    @Test
    void findCapabilities_c2cSellerReceivesOpenCategoryListingOnly() {
        CatalogMerchantAvailabilityEntity entity = new CatalogMerchantAvailabilityEntity();
        entity.setMerchantId("m-c2c");
        entity.setStatus("ACTIVE");
        entity.setMerchantType("C2C_SELLER");
        when(availabilityRepository.findByMerchantId("m-c2c")).thenReturn(Optional.of(entity));

        SellerListingCapabilityAdapter adapter = new SellerListingCapabilityAdapter(availabilityRepository);
        Set<ListingCapability> capabilities = adapter.findCapabilities(new CommonId("m-c2c"));

        assertThat(capabilities).containsExactly(ListingCapability.OPEN_CATEGORY_LISTING);
    }

    @Test
    void findCapabilities_businessMerchantReceivesRestrictedCategoryListing() {
        CatalogMerchantAvailabilityEntity entity = new CatalogMerchantAvailabilityEntity();
        entity.setMerchantId("m-3p");
        entity.setStatus("ACTIVE");
        entity.setMerchantType("THIRD_PARTY");
        when(availabilityRepository.findByMerchantId("m-3p")).thenReturn(Optional.of(entity));

        SellerListingCapabilityAdapter adapter = new SellerListingCapabilityAdapter(availabilityRepository);
        Set<ListingCapability> capabilities = adapter.findCapabilities(new CommonId("m-3p"));

        assertThat(capabilities).containsExactlyInAnyOrder(
                ListingCapability.OPEN_CATEGORY_LISTING,
                ListingCapability.RESTRICTED_CATEGORY_LISTING
        );
    }
}
