package com.merchant.domain.service;

import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public final class MerchantAuthorityDelegationService {

    public Set<String> resolveAssignableAuthorities(
            Set<String> merchantAuthorityCeiling,
            Set<String> actorAuthorities
    ) {
        if (merchantAuthorityCeiling == null || merchantAuthorityCeiling.isEmpty()
                || actorAuthorities == null || actorAuthorities.isEmpty()) {
            return Set.of();
        }
        Set<String> normalizedCeiling = normalizeSet(merchantAuthorityCeiling);
        return actorAuthorities.stream()
                .filter(code -> code != null && !code.isBlank())
                .map(code -> code.trim().toUpperCase(Locale.ROOT))
                .filter(normalizedCeiling::contains)
                .collect(Collectors.toUnmodifiableSet());
    }

    public Set<String> requireDelegableAuthorities(
            Set<String> requestedAuthorityCodes,
            Set<String> merchantAuthorityCeiling,
            Set<String> actorAuthorities
    ) {
        Set<String> allowed = resolveAssignableAuthorities(merchantAuthorityCeiling, actorAuthorities);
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
                MerchantDomainError error = new MerchantDomainError.AuthorityDelegationForbidden(code);
                throw new MerchantDomainException(
                        error,
                        "Requested authority cannot be delegated within merchant scope: " + code
                );
            }
            normalized.add(code);
        }
        return Set.copyOf(normalized);
    }

    private static Set<String> normalizeSet(Set<String> raw) {
        return raw.stream()
                .filter(code -> code != null && !code.isBlank())
                .map(code -> code.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }
}
