package com.merchant.application.policy;

import com.grab.security.core.role.RolePermissionReference;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.security.MerchantAdminAccessProfile;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public final class MerchantRoleDelegationPolicy {

    private final Set<String> declaredMerchantAuthorities;

    public MerchantRoleDelegationPolicy() {
        this.declaredMerchantAuthorities = MerchantAdminAccessProfile.DECLARATION.permissions().stream()
                .map(RolePermissionReference::code)
                .collect(Collectors.toUnmodifiableSet());
    }

    public Set<String> resolveAssignableAuthorities(Set<String> actorAuthorities) {
        if (actorAuthorities == null || actorAuthorities.isEmpty()) {
            return Set.of();
        }
        return actorAuthorities.stream()
                .filter(code -> code != null && !code.isBlank())
                .map(code -> code.trim().toUpperCase(Locale.ROOT))
                .filter(declaredMerchantAuthorities::contains)
                .collect(Collectors.toUnmodifiableSet());
    }

    public Set<String> requireDelegableAuthorities(
            Set<String> requestedAuthorityCodes,
            Set<String> actorAuthorities
    ) {
        Set<String> allowed = resolveAssignableAuthorities(actorAuthorities);
        if (requestedAuthorityCodes == null) {
            return Set.of();
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String requested : requestedAuthorityCodes) {
            if (requested == null || requested.isBlank()) {
                continue;
            }
            String code = requested.trim().toUpperCase(Locale.ROOT);
            if (!allowed.contains(code)) {
                MerchantServiceError error = new MerchantServiceError.AuthorityDelegationForbidden(code);
                throw new MerchantServiceException(
                        error,
                        "Requested authority cannot be delegated within merchant scope: " + code
                );
            }
            normalized.add(code);
        }
        return Set.copyOf(normalized);
    }
}
