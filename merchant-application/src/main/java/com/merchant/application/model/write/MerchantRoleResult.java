package com.merchant.application.model.write;

import java.util.Set;

public record MerchantRoleResult(
        String code,
        String name,
        String description,
        String kind,
        boolean active,
        boolean assignable,
        Set<String> authorities,
        String scopeKey,
        String scopeId
) {
    public MerchantRoleResult {
        authorities = authorities == null ? Set.of() : Set.copyOf(authorities);
    }
}
