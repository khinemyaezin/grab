package com.identity.application.service;

import com.identity.application.model.read.FindAssignableRoleQuery;
import com.identity.application.model.write.RoleResult;
import com.identity.application.port.inbound.FindAssignableRoleUseCase;
import com.identity.application.port.outbound.RoleQueryPort;
import lombok.RequiredArgsConstructor;

import java.util.Locale;
import java.util.Optional;

@RequiredArgsConstructor
public class FindAssignableRoleService implements FindAssignableRoleUseCase {

    private final RoleQueryPort roleQueryPort;

    @Override
    public Optional<RoleResult> execute(FindAssignableRoleQuery query) {
        if (query == null || query.roleCode() == null || query.roleCode().isBlank()) {
            return Optional.empty();
        }
        String normalizedCode = query.roleCode().trim().toUpperCase(Locale.ROOT);
        return roleQueryPort.findAssignableRoleByCode(normalizedCode);
    }
}
