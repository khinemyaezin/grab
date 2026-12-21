package com.identity.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

import java.time.Instant;
import java.util.Set;

public record ResendAccessInvitationCommand(
        Id invitationId,
        Instant expiresAt,
        String actorScopeKey,
        String actorScopeId,
        Set<String> actorRoleCodes
) implements Command<AccessInvitationResult> {
}
