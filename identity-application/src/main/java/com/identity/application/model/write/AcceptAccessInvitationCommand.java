package com.identity.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

public record AcceptAccessInvitationCommand(
        Id invitationId,
        String acceptanceToken,
        String expectedScopeKey,
        String expectedScopeId,
        Id userId,
        String userEmail
) implements Command<AccessAssignmentResult> {
}
