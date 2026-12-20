package com.identity.application.model.read;

import java.time.Instant;

public record AccessInvitationView(
        String id,
        String inviteeEmail,
        String roleCode,
        String scopeKey,
        String scopeId,
        String status,
        String invitedBy,
        Instant expiresAt,
        Instant createdAt
) {
}
