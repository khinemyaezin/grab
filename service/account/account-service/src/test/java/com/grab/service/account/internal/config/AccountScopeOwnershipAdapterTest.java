package com.grab.service.account.internal.config;

import com.merchant.application.model.read.StorefrontView;
import com.merchant.application.port.outbound.StorefrontQueryPort;
import com.merchant.domain.enums.StorefrontStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AccountScopeOwnershipAdapterTest {

    @Test
    void isResourceOwnedByScope_verifiesMerchantOwnsStorefrontAndBlocksCrossMerchant() {
        StorefrontQueryPort storefrontQueryPort = mock(StorefrontQueryPort.class);
        StorefrontView sf1 = new StorefrontView(
                "sf-1", "mer-1", "ch-1", "Main Store", "main-store",
                StorefrontStatus.ACTIVE, null, Instant.now(), Instant.now(), 1L
        );
        when(storefrontQueryPort.findById("sf-1")).thenReturn(Optional.of(sf1));
        when(storefrontQueryPort.findById("sf-missing")).thenReturn(Optional.empty());

        AccountScopeOwnershipAdapter adapter = new AccountScopeOwnershipAdapter(storefrontQueryPort);

        assertThat(adapter.isResourceOwnedByScope("merchant.account", "mer-1", "merchant.storefront", "sf-1")).isTrue();
        assertThat(adapter.isResourceOwnedByScope("merchant.account", "mer-2", "merchant.storefront", "sf-1")).isFalse();
        assertThat(adapter.isResourceOwnedByScope("merchant.account", "mer-1", "merchant.storefront", "sf-missing")).isFalse();
        assertThat(adapter.isResourceOwnedByScope("merchant.storefront", "sf-1", "merchant.storefront", "sf-2")).isFalse();
        assertThat(adapter.isResourceOwnedByScope("merchant.storefront", "sf-1", "merchant.storefront", "sf-1")).isTrue();
    }
}
