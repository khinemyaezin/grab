package com.grab.service.account.merchant.internal.security;

import com.grab.security.core.scope.ScopeBinding;
import com.grab.security.core.scope.ScopeTargetResolution;
import com.grab.security.core.scope.ScopeTargetResolver;
import com.merchant.application.model.read.StorefrontView;
import com.merchant.application.port.outbound.StorefrontQueryPort;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Component
public class StorefrontScopeTargetResolver implements ScopeTargetResolver {

    public static final String RESOURCE_TYPE = "merchant.storefront";

    private final StorefrontQueryPort storefrontQueryPort;

    public StorefrontScopeTargetResolver(StorefrontQueryPort storefrontQueryPort) {
        this.storefrontQueryPort = Objects.requireNonNull(storefrontQueryPort, "storefrontQueryPort is required");
    }

    @Override
    public String resourceType() {
        return RESOURCE_TYPE;
    }

    @Override
    public ScopeTargetResolution resolve(String resourceId) {
        if (resourceId == null || resourceId.isBlank()) {
            return new ScopeTargetResolution.Unresolvable("Storefront id must not be blank");
        }
        Optional<StorefrontView> found = storefrontQueryPort.findById(resourceId);
        if (found.isEmpty()) {
            return new ScopeTargetResolution.NotFound();
        }
        StorefrontView view = found.get();
        String storefrontId = view.id();
        String merchantId = view.merchantId();
        if (isBlank(storefrontId) || isBlank(merchantId)) {
            return new ScopeTargetResolution.Unresolvable("Storefront ownership identifiers are missing");
        }
        ScopeBinding storefrontBinding = new ScopeBinding(
                MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
                storefrontId
        );
        ScopeBinding merchantBinding = new ScopeBinding(
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                merchantId
        );
        return ScopeTargetResolution.Owned.of(storefrontBinding, merchantBinding);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
