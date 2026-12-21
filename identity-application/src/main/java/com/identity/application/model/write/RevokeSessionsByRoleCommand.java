package com.identity.application.model.write;

import com.grab.framework.cqrs.command.Command;

public record RevokeSessionsByRoleCommand(
        String scopeKey,
        String scopeId,
        String roleCode
) implements Command<Void> {
}
