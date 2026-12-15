package com.identity.application.model.write;

import com.grab.framework.cqrs.command.Command;

import java.util.Set;

public record CreateRoleCommand(
        String code,
        String name,
        String description,
        Set<String> authorityCodes,
        Set<String> allowedAuthorityCodes
) implements Command<RoleResult> {
    public CreateRoleCommand(
            String code,
            String name,
            String description,
            Set<String> authorityCodes
    ) {
        this(code, name, description, authorityCodes, null);
    }
}
