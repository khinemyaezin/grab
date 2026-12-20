package com.identity.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.identity.domain.valueobject.AccessScope;

import java.util.Set;

public record CreateRoleCommand(
        String code,
        String name,
        String description,
        AccessScope scope,
        Set<String> authorityCodes
) implements Command<RoleResult> {
}
