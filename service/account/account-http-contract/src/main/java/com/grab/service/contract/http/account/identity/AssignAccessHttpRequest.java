package com.grab.service.contract.http.account.identity;

import java.time.Instant;
import java.util.Set;

public record AssignAccessHttpRequest(
        String userId,
        String roleCode,
        String scopeKey,
        String scopeId,
        Instant expiresAt,
        String assignedBy,
        String actorScopeKey,
        String actorScopeId,
        Set<String> actorRoleCodes
) {}
