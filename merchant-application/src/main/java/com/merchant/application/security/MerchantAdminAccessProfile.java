package com.merchant.application.security;

import com.grab.security.core.role.RoleDeclaration;
import com.grab.security.core.role.RolePermissionReference;
import com.merchant.domain.valueobject.MerchantRole;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class MerchantAdminAccessProfile {
    public static final String ADMIN_ROLE_CODE = MerchantRole.MERCHANT_ADMIN;
    public static final String MERCHANT_SCOPE_KEY = MerchantScopeManifest.ACCOUNT_SCOPE_KEY;

    public static final RoleDeclaration DECLARATION = new RoleDeclaration(
            "merchant",
            ADMIN_ROLE_CODE,
            MERCHANT_SCOPE_KEY,
            3,
            Map.of(
                    "identity", 1,
                    "merchant", 1,
                    "catalog", 1,
                    "inventory", 1,
                    "saleschannel", 3
            ),
            List.of(
                    new RolePermissionReference("identity", "ACCESS_ASSIGNMENT_READ"),
                    new RolePermissionReference("identity", "ACCESS_ASSIGNMENT_WRITE"),
                    new RolePermissionReference("identity", "ACCESS_INVITATION_WRITE"),
                    new RolePermissionReference("identity", "ROLE_READ"),
                    new RolePermissionReference("identity", "ROLE_WRITE"),
                    new RolePermissionReference("merchant", "MERCHANT_PROFILE_READ"),
                    new RolePermissionReference("merchant", "MERCHANT_PROFILE_WRITE"),
                    new RolePermissionReference("merchant", "MERCHANT_STOREFRONT_READ"),
                    new RolePermissionReference("merchant", "MERCHANT_STOREFRONT_WRITE"),
                    new RolePermissionReference("catalog", "CATALOG_READ"),
                    new RolePermissionReference("catalog", "CATALOG_WRITE"),
                    new RolePermissionReference("inventory", "INVENTORY_READ"),
                    new RolePermissionReference("inventory", "INVENTORY_WRITE"),
                    new RolePermissionReference("saleschannel", "SALES_CHANNEL_READ"),
                    new RolePermissionReference("saleschannel", "SALES_CHANNEL_WRITE"),
                    new RolePermissionReference("saleschannel", "SALES_CHANNEL_KEY_READ"),
                    new RolePermissionReference("saleschannel", "SALES_CHANNEL_KEY_WRITE")
            )
    );

    private static final Set<String> DECLARED_AUTHORITY_CODES = DECLARATION.permissions().stream()
            .map(RolePermissionReference::code)
            .collect(Collectors.toUnmodifiableSet());

    private MerchantAdminAccessProfile() {
    }

    public static Set<String> declaredAuthorityCodes() {
        return DECLARED_AUTHORITY_CODES;
    }

    public static String toRoleCode(String roleName) {
        if (roleName == null || roleName.isBlank()) {
            return null;
        }
        String trimmed = roleName.trim();
        if ("MERCHANT_ADMIN".equalsIgnoreCase(trimmed)) {
            return ADMIN_ROLE_CODE;
        }
        return trimmed;
    }
}
