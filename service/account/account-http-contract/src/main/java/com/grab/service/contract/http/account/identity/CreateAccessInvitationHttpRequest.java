package com.grab.service.contract.http.account.identity;

import java.time.Instant;
import java.util.Set;

public record CreateAccessInvitationHttpRequest(
        String inviteeEmail,
        String roleCode,
        String scopeKey,
        String scopeId,
        Instant expiresAt,
        String invitedBy,
        String actorScopeKey,
        String actorScopeId,
        Set<String> actorRoleCodes
) {
}
