package com.grab.service.account.identity.internal.adapter.outbound;

import com.grab.security.core.scope.ScopeBinding;
import com.grab.security.core.scope.ScopeTargetResolution;
import com.grab.security.core.scope.ScopeTargetResolver;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ScopeOwnershipAdapterTest {

    @Test
    void isResourceOwnedByScope_resolvesOwnershipAcrossArbitraryHierarchyViaResolvers() {
        ScopeTargetResolver storefrontResolver = new ScopeTargetResolver() {
            @Override
            public String resourceType() {
                return "merchant.storefront";
            }

            @Override
            public ScopeTargetResolution resolve(String resourceId) {
                if ("sf-1".equals(resourceId)) {
                    ScopeBinding leaf = new ScopeBinding("merchant.storefront", "sf-1");
                    ScopeBinding merchant = new ScopeBinding("merchant.account", "mer-1");
                    return ScopeTargetResolution.Owned.of(leaf, merchant);
                }
                return new ScopeTargetResolution.NotFound();
            }
        };

        ScopeTargetResolver warehouseResolver = new ScopeTargetResolver() {
            @Override
            public String resourceType() {
                return "merchant.warehouse";
            }

            @Override
            public ScopeTargetResolution resolve(String resourceId) {
                if ("wh-1".equals(resourceId)) {
                    ScopeBinding leaf = new ScopeBinding("merchant.warehouse", "wh-1");
                    ScopeBinding storefront = new ScopeBinding("merchant.storefront", "sf-1");
                    ScopeBinding merchant = new ScopeBinding("merchant.account", "mer-1");
                    return ScopeTargetResolution.Owned.of(leaf, storefront, merchant);
                }
                return new ScopeTargetResolution.Unresolvable("missing warehouse owner");
            }
        };

        ScopeOwnershipAdapter adapter = new ScopeOwnershipAdapter(List.of(storefrontResolver, warehouseResolver));

        assertThat(adapter.isResourceOwnedByScope("merchant.account", "mer-1", "merchant.storefront", "sf-1")).isTrue();
        assertThat(adapter.isResourceOwnedByScope("merchant.account", "mer-2", "merchant.storefront", "sf-1")).isFalse();
        assertThat(adapter.isResourceOwnedByScope("merchant.account", "mer-1", "merchant.storefront", "sf-missing")).isFalse();
        assertThat(adapter.isResourceOwnedByScope("merchant.storefront", "sf-1", "merchant.storefront", "sf-2")).isFalse();
        assertThat(adapter.isResourceOwnedByScope("merchant.storefront", "sf-1", "merchant.storefront", "sf-1")).isTrue();
        assertThat(adapter.isResourceOwnedByScope("merchant.storefront", "sf-1", "merchant.warehouse", "wh-1")).isTrue();
        assertThat(adapter.isResourceOwnedByScope("merchant.account", "mer-1", "merchant.warehouse", "wh-1")).isTrue();
        assertThat(adapter.isResourceOwnedByScope("merchant.account", "mer-2", "merchant.warehouse", "wh-1")).isFalse();
        assertThat(adapter.isResourceOwnedByScope("merchant.account", "mer-1", "merchant.warehouse", "wh-bad")).isFalse();
        assertThat(adapter.isResourceOwnedByScope("merchant.account", "mer-1", "unknown.scope", "x-1")).isFalse();
    }
}
