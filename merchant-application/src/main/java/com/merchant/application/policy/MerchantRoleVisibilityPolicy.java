package com.merchant.application.policy;

import com.merchant.application.security.MerchantAdminAccessProfile;

import java.util.Set;

public final class MerchantRoleVisibilityPolicy {
    private static final String SYSTEM_KIND = "SYSTEM";
    private static final String CUSTOM_KIND = "CUSTOM";
    private static final Set<String> MERCHANT_SYSTEM_ROLE_CODES = Set.of(MerchantAdminAccessProfile.ADMIN_ROLE_CODE);

    private MerchantRoleVisibilityPolicy() {
    }

    public static boolean isVisibleInScope(
            String code,
            String kind,
            String entryScopeKey,
            String entryScopeId,
            String targetScopeKey,
            String targetScopeId
    ) {
        if (code == null || code.isBlank() || kind == null || kind.isBlank()) {
            return false;
        }
        if (CUSTOM_KIND.equalsIgnoreCase(kind)) {
            return targetScopeKey != null
                    && targetScopeId != null
                    && targetScopeKey.equalsIgnoreCase(entryScopeKey)
                    && targetScopeId.equals(entryScopeId);
        }
        if (SYSTEM_KIND.equalsIgnoreCase(kind)) {
            boolean unscoped = entryScopeKey == null || entryScopeKey.isBlank();
            return unscoped && MERCHANT_SYSTEM_ROLE_CODES.stream()
                    .anyMatch(allowed -> allowed.equalsIgnoreCase(code.trim()));
        }
        return false;
    }

    public static boolean isAssignableInScope(
            String code,
            String kind,
            boolean active,
            boolean assignable,
            String entryScopeKey,
            String entryScopeId,
            String targetScopeKey,
            String targetScopeId
    ) {
        return active
                && assignable
                && isVisibleInScope(code, kind, entryScopeKey, entryScopeId, targetScopeKey, targetScopeId);
    }
}
