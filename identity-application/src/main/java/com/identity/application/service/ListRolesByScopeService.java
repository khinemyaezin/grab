package com.identity.application.service;

import com.identity.application.model.read.ListRolesByScopeQuery;
import com.identity.application.model.read.ListRolesResult;
import com.identity.application.port.inbound.ListRolesByScopeUseCase;
import com.identity.application.port.outbound.RoleQueryPort;
import lombok.RequiredArgsConstructor;

import java.util.List;

@RequiredArgsConstructor
public class ListRolesByScopeService implements ListRolesByScopeUseCase {

    private final RoleQueryPort roleQueryPort;

    @Override
    public List<ListRolesResult> execute(ListRolesByScopeQuery query) {
        if (query == null) {
            return List.of();
        }
        return roleQueryPort.findAllByScopeIsNullOrScope(query.scopeKey(), query.scopeId()).stream()
                .map(role -> new ListRolesResult(
                        role.code(),
                        role.name(),
                        role.description(),
                        role.kind(),
                        role.active(),
                        role.assignable(),
                        role.authorityCodes(),
                        role.scopeKey(),
                        role.scopeId()
                ))
                .toList();
    }
}
