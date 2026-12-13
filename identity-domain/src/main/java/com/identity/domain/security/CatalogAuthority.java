package com.identity.domain.security;

import com.grab.security.core.ScopeDeclaration.Lifecycle;

public record CatalogAuthority(String code, String owner, Lifecycle lifecycle, boolean locallyEnabled, int sourceRevision) {
    public boolean isEffective() {
        return lifecycle == Lifecycle.ACTIVE && locallyEnabled && sourceRevision > 0 && owner != null && !owner.isBlank();
    }
}
