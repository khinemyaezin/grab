package com.grab.service.contract.http.account.scim;

import java.util.Set;

public record ScimAccessContext(
        String assignmentId,
        String scopeKey,
        String scopeId,
        String role,
        String displayName,
        Set<String> authorities
) {
    public ScimAccessContext {
        authorities = authorities == null ? Set.of() : Set.copyOf(authorities);
    }
}
