package com.grab.service.account.internal.config;

import com.identity.application.port.outbound.ScopeOwnershipPort;
import com.merchant.application.model.read.StorefrontView;
import com.merchant.application.port.outbound.StorefrontQueryPort;
import com.merchant.application.security.MerchantScopeManifest;

import java.util.Optional;

public final class AccountScopeOwnershipAdapter implements ScopeOwnershipPort {

    private final StorefrontQueryPort storefrontQueryPort;

    public AccountScopeOwnershipAdapter(StorefrontQueryPort storefrontQueryPort) {
        this.storefrontQueryPort = storefrontQueryPort;
    }

    @Override
    public boolean isResourceOwnedByScope(
            String actorScopeKey,
            String actorScopeId,
            String targetScopeKey,
            String targetScopeId
    ) {
        if (isBlank(actorScopeKey) || isBlank(actorScopeId) || isBlank(targetScopeKey) || isBlank(targetScopeId)) {
            return false;
        }
        String normalizedActorKey = actorScopeKey.trim();
        String normalizedTargetKey = targetScopeKey.trim();
        String normalizedActorId = actorScopeId.trim();
        String normalizedTargetId = targetScopeId.trim();
        if (normalizedActorKey.equalsIgnoreCase(normalizedTargetKey)) {
            return normalizedActorId.equals(normalizedTargetId);
        }
        boolean merchantToStorefront = MerchantScopeManifest.ACCOUNT_SCOPE_KEY.equalsIgnoreCase(normalizedActorKey)
                && MerchantScopeManifest.STOREFRONT_SCOPE_KEY.equalsIgnoreCase(normalizedTargetKey);
        if (!merchantToStorefront || storefrontQueryPort == null) {
            return false;
        }
        Optional<StorefrontView> storefront = storefrontQueryPort.findById(normalizedTargetId);
        if (storefront.isEmpty()) {
            return false;
        }
        String ownerMerchantId = storefront.get().merchantId();
        return normalizedActorId.equals(ownerMerchantId);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
