package com.identity.application.service;

import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.model.write.AccessAssignmentResult;
import com.identity.application.model.write.ChangeAccessStatusCommand;
import com.identity.application.port.inbound.ChangeAccessStatusUseCase;
import com.identity.application.port.outbound.ScopeOwnershipPort;
import com.identity.domain.aggregate.AccessAssignment;
import com.identity.domain.aggregate.SecurityCatalog;
import com.identity.domain.aggregate.User;
import com.identity.domain.enums.AccessAssignmentStatus;
import com.identity.domain.port.outbound.AccessAssignmentRepository;
import com.identity.domain.port.outbound.SecurityCatalogRepository;
import com.identity.domain.port.outbound.SessionStore;
import com.identity.domain.port.outbound.UserRepository;
import com.identity.domain.valueobject.AccessScope;
import com.identity.domain.valueobject.ScopeHierarchy;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class ChangeAccessStatusService implements ChangeAccessStatusUseCase {
    private final SecurityCatalogRepository catalogs;
    private final AccessAssignmentRepository assignments;
    private final SessionStore sessions;
    private final UserRepository users;
    private final ScopeOwnershipPort scopeOwnershipPort;

    @Override
    public AccessAssignmentResult execute(ChangeAccessStatusCommand command) {
        AccessAssignment assignment = assignments.findById(command.assignmentId()).orElseThrow(() ->
                new IdentityServiceException(
                        new IdentityServiceError.AccessAssignmentNotFound(command.assignmentId().getValue()),
                        "Access assignment not found"
                )
        );
        Optional<User> userLookup = users.findByIdForUpdate(assignment.getUserId());
        if (userLookup.isEmpty()) {
            userLookup = users.findById(assignment.getUserId());
        }
        userLookup.orElseThrow(() -> new IdentityServiceException(
                new IdentityServiceError.UserNotFound(assignment.getUserId().getValue()),
                "User not found"
        ));
        SecurityCatalog catalog = catalogs.loadForUpdate();
        ScopeHierarchy hierarchy = catalog.hierarchy();
        AccessScope actorScope = AccessScope.from(command.actorScopeKey(), command.actorScopeId());
        actorScope.requireEncompasses(assignment.getScope(), hierarchy);
        ScopeOwnershipGuard.requireOwnedIfCrossScope(scopeOwnershipPort, actorScope, assignment.getScope());
        assignment.changeStatus(command.requestedStatus(), command.actorId());
        AccessAssignment saved = assignments.save(assignment);
        if (saved.getStatus() != AccessAssignmentStatus.ACTIVE && sessions != null) {
            sessions.revokeByAssignment(saved.getId().getValue());
        }
        return AccessAssignmentResult.from(saved);
    }
}
