package com.identity.application.model.write;

import com.grab.framework.cqrs.command.Command;

import java.util.Set;

public record ManageAuthorityCommand(
        String roleCode,
        String authorityCode,
        boolean assign,
        Set<String> allowedAuthorityCodes
) implements Command<RoleResult> {
    public ManageAuthorityCommand(String roleCode, String authorityCode, boolean assign) {
        this(roleCode, authorityCode, assign, null);
    }
}
