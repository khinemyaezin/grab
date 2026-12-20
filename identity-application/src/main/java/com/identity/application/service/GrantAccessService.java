package com.identity.application.service;

import com.grab.framework.id.IdGenerator;
import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.model.write.AccessAssignmentResult;
import com.identity.application.model.write.GrantAccessCommand;
import com.identity.application.port.inbound.GrantAccessUseCase;
import com.identity.application.port.outbound.ScopeOwnershipPort;
import com.identity.domain.aggregate.AccessAssignment;
import com.identity.domain.aggregate.Role;
import com.identity.domain.aggregate.SecurityCatalog;
import com.identity.domain.aggregate.User;
import com.identity.domain.port.outbound.AccessAssignmentRepository;
import com.identity.domain.port.outbound.RoleRepository;
import com.identity.domain.port.outbound.SecurityCatalogRepository;
import com.identity.domain.port.outbound.SessionStore;
import com.identity.domain.port.outbound.UserRepository;
import com.identity.domain.service.RoleCatalogDomainService;
import com.identity.domain.valueobject.AccessScope;
import com.identity.domain.valueobject.ScopeHierarchy;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Optional;

@RequiredArgsConstructor
public class GrantAccessService implements GrantAccessUseCase {
    private final UserRepository users;
    private final RoleRepository roles;
    private final AccessAssignmentRepository assignments;
    private final IdGenerator ids;
    private final ScopeOwnershipPort scopeOwnershipPort;
    private final SecurityCatalogRepository catalogs;
    private final SessionStore sessions;
    private final RoleCatalogDomainService roleCatalogService;

    @Override
    public AccessAssignmentResult execute(GrantAccessCommand command) {
        Optional<User> userLookup = users.findByIdForUpdate(command.userId());
        if (userLookup.isEmpty()) {
            userLookup = users.findById(command.userId());
        }
        userLookup.orElseThrow(() -> new IdentityServiceException(
                new IdentityServiceError.UserNotFound(command.userId().getValue()),
                "User not found"
        ));
        AccessScope targetScope = AccessScope.from(command.scopeKey(), command.scopeId());
        String requestedRoleCode = command.roleCode();
        Optional<Role> scopedRole = roles.findByCodeAndScope(requestedRoleCode, targetScope);
        Optional<Role> globalRole = scopedRole.isPresent() ? Optional.empty() : roles.findByCode(requestedRoleCode);
        Role role = roleCatalogService.resolveAssignableRole(targetScope, scopedRole, globalRole);
        if (role == null) {
            IdentityServiceError error = new IdentityServiceError.RoleNotFound(requestedRoleCode);
            throw new IdentityServiceException(error, "Role not found");
        }
        AccessScope actorScope = AccessScope.from(command.actorScopeKey(), command.actorScopeId());
        SecurityCatalog catalog = catalogs.loadForUpdate();
        ScopeHierarchy hierarchy = catalog.hierarchy();
        actorScope.requireEncompasses(targetScope, hierarchy);
        ScopeOwnershipGuard.requireOwnedIfCrossScope(scopeOwnershipPort, actorScope, targetScope);
        expirePreviousAssignmentIfDue(command, targetScope);
        if (assignments.existsCurrent(command.userId(), role.getCode(), targetScope)) {
            IdentityServiceError error = new IdentityServiceError.AccessAssignmentExists(
                    command.userId().getValue(),
                    role.getCode(),
                    targetScope.scopeId()
            );
            throw new IdentityServiceException(error, "Access assignment already exists");
        }
        AccessAssignment assignment = AccessAssignment.create(
                ids.generateId(),
                command.userId(),
                role.getCode(),
                targetScope,
                command.assignedBy(),
                command.expiresAt()
        );
        AccessAssignment saved = assignments.save(assignment);
        return AccessAssignmentResult.from(saved);
    }

    private void expirePreviousAssignmentIfDue(GrantAccessCommand command, AccessScope scope) {
        Instant now = Instant.now();
        assignments.findCurrent(command.userId(), command.roleCode(), scope)
                .filter(assignment -> assignment.expireIfDue(now))
                .ifPresent(assignments::save);
    }
}
