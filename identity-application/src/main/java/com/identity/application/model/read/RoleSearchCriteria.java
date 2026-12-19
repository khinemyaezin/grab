package com.identity.application.model.read;

import com.identity.domain.enums.RoleKind;
import com.identity.domain.valueobject.AccessScope;

import java.util.Set;

public record RoleSearchCriteria(
        String query,
        String code,
        RoleKind kind,
        Boolean active,
        Boolean assignable,
        String authorityCode,
        AccessScope scope,
        boolean includeUnscoped,
        Set<String> allowedUnscopedSystemRoleCodes
) {
    public RoleSearchCriteria {
        allowedUnscopedSystemRoleCodes = allowedUnscopedSystemRoleCodes == null
                ? null
                : Set.copyOf(allowedUnscopedSystemRoleCodes);
    }

    public RoleSearchCriteria(
            String query,
            String code,
            RoleKind kind,
            Boolean active,
            Boolean assignable,
            String authorityCode,
            AccessScope scope,
            boolean includeUnscoped
    ) {
        this(query, code, kind, active, assignable, authorityCode, scope, includeUnscoped, null);
    }

    public static RoleSearchCriteria empty() {
        return new RoleSearchCriteria(null, null, null, null, null, null, null, false, null);
    }

    public static RoleSearchCriteria byQuery(String query) {
        return new RoleSearchCriteria(query, null, null, null, null, null, null, false, null);
    }
}
