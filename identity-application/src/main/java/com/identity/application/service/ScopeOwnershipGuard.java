package com.identity.application.service;

import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.port.outbound.ScopeOwnershipPort;
import com.identity.domain.valueobject.AccessScope;

final class ScopeOwnershipGuard {

    private ScopeOwnershipGuard() {
    }

    static void requireOwnedIfCrossScope(
            ScopeOwnershipPort ownershipPort,
            AccessScope actorScope,
            AccessScope targetScope
    ) {
        if (ownershipPort == null || actorScope.isGlobal() || actorScope.key().equals(targetScope.key())) {
            return;
        }
        boolean owned = ownershipPort.isResourceOwnedByScope(
                actorScope.key().value(),
                actorScope.scopeId(),
                targetScope.key().value(),
                targetScope.scopeId()
        );
        if (!owned) {
            IdentityServiceError error = new IdentityServiceError.ScopeOwnershipViolation(
                    actorScope.scopeId(),
                    targetScope.scopeId()
            );
            throw new IdentityServiceException(error, "Target resource does not belong to actor scope");
        }
    }
}
