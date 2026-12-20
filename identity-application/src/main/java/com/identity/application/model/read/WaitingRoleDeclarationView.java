package com.identity.application.model.read;

import com.grab.security.core.role.RoleDeclaration;

import java.time.Instant;

public record WaitingRoleDeclarationView(
        RoleDeclaration declaration,
        String eventId,
        String contentDigest,
        Instant receivedAt
) {
}
