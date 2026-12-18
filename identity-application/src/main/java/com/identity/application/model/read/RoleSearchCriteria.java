package com.identity.application.model.read;

import com.identity.domain.enums.RoleKind;
import com.identity.domain.valueobject.AccessScope;

public record RoleSearchCriteria(
        String query,
        String code,
        RoleKind kind,
        Boolean active,
        Boolean assignable,
        String authorityCode,
        AccessScope scope,
        boolean includeUnscoped
) {
    public static RoleSearchCriteria empty() {
        return new RoleSearchCriteria(null, null, null, null, null, null, null, false);
    }

    public static RoleSearchCriteria byQuery(String query) {
        return new RoleSearchCriteria(query, null, null, null, null, null, null, false);
    }
}
