package com.identity.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.identity.domain.valueobject.AccessScope;

import java.util.Set;

public record UpdateRoleCommand(
        String roleCode,
        AccessScope scope,
        String name,
        String description,
        boolean active,
        Set<String> authorityCodes
) implements Command<RoleResult> {
}
