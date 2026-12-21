package com.identity.application.service;

import com.grab.framework.id.Id;
import com.identity.application.model.write.RevokeSessionsByRoleCommand;
import com.identity.application.port.inbound.RevokeSessionsByRoleUseCase;
import com.identity.domain.aggregate.AccessAssignment;
import com.identity.domain.port.outbound.AccessAssignmentRepository;
import com.identity.domain.port.outbound.SessionStore;
import com.identity.domain.valueobject.AccessScope;
import lombok.RequiredArgsConstructor;

import java.util.List;

@RequiredArgsConstructor
public class RevokeSessionsByRoleService implements RevokeSessionsByRoleUseCase {
    private final AccessAssignmentRepository assignments;
    private final SessionStore sessions;

    @Override
    public void execute(RevokeSessionsByRoleCommand command) {
        String scopeKey = command.scopeKey();
        String scopeId = command.scopeId();
        String roleCode = command.roleCode();
        if (scopeKey == null || scopeKey.isBlank() || scopeId == null || scopeId.isBlank()) {
            return;
        }
        if (roleCode == null || roleCode.isBlank()) {
            return;
        }
        AccessScope scope = AccessScope.from(scopeKey, scopeId);
        List<AccessAssignment> affected = assignments.findActiveByScopeAndRole(scope, roleCode);
        for (AccessAssignment assignment : affected) {
            Id assignmentId = assignment.getId();
            String assignmentIdValue = assignmentId.getValue();
            sessions.revokeByAssignment(assignmentIdValue);
        }
    }
}
