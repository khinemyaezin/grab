package com.identity.application.model.read;

import com.identity.domain.enums.RoleKind;

public record RoleSearchCriteria(
        String query,
        String code,
        RoleKind kind,
        Boolean active,
        Boolean assignable,
        String authorityCode
) {
    public static RoleSearchCriteria empty() {
        return new RoleSearchCriteria(null, null, null, null, null, null);
    }

    public static RoleSearchCriteria byQuery(String query) {
        return new RoleSearchCriteria(query, null, null, null, null, null);
    }
}
