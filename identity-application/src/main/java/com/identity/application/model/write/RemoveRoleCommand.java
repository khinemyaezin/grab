package com.identity.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.identity.domain.valueobject.AccessScope;

public record RemoveRoleCommand(
        String roleCode,
        AccessScope scope
) implements Command<Void> {
}
