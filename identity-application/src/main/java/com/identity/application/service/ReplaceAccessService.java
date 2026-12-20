package com.identity.application.service;

import com.grab.framework.id.IdGenerator;
import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.model.write.AccessAssignmentResult;
import com.identity.application.model.write.ReplaceAccessCommand;
import com.identity.application.port.inbound.ReplaceAccessUseCase;
import com.identity.domain.aggregate.AccessAssignment;
import com.identity.domain.aggregate.Role;
import com.identity.domain.aggregate.SecurityCatalog;
import com.identity.domain.aggregate.User;
import com.identity.domain.port.outbound.AccessAssignmentRepository;
import com.identity.domain.port.outbound.RoleRepository;
import com.identity.domain.port.outbound.SecurityCatalogRepository;
import com.identity.domain.port.outbound.SessionStore;
import com.identity.domain.port.outbound.UserRepository;
import com.identity.domain.service.AccessReplacementDomainService;
import com.identity.domain.service.AccessReplacementDomainService.AccessReplacementOutcome;
import com.identity.domain.service.RoleCatalogDomainService;
import com.identity.domain.valueobject.AccessScope;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
public class ReplaceAccessService implements ReplaceAccessUseCase {
    private final UserRepository users;
    private final RoleRepository roles;
    private final AccessAssignmentRepository assignments;
    private final SessionStore sessions;
    private final IdGenerator ids;
    private final SecurityCatalogRepository catalogs;
    private final RoleCatalogDomainService roleCatalogService;
    private final AccessReplacementDomainService accessReplacementService;

    @Override
    public AccessAssignmentResult execute(ReplaceAccessCommand command) {
        Optional<User> userLookup = users.findByIdForUpdate(command.userId());
        if (userLookup.isEmpty()) {
            userLookup = users.findById(command.userId());
        }
        userLookup.orElseThrow(() -> new IdentityServiceException(
                new IdentityServiceError.UserNotFound(command.userId().getValue()),
                "User not found"
        ));

        AccessScope scope = AccessScope.from(command.scopeKey(), command.scopeId());
        Instant now = Instant.now();
        List<AccessAssignment> currentAssignments = assignments.findCurrentByUserAndScope(command.userId(), scope);

        String replacementRoleCode = normalizeOptionalCode(command.replacementRoleCode());
        Optional<Role> replacementRole = Optional.empty();
        if (replacementRoleCode != null) {
            SecurityCatalog catalog = catalogs.loadForUpdate();
            catalog.requireEffectiveScope(scope.key().value());
            Optional<Role> scopedRole = roles.findByCodeAndScope(replacementRoleCode, scope);
            Optional<Role> globalRole = scopedRole.isPresent() ? Optional.empty() : roles.findByCode(replacementRoleCode);
            Role resolved = roleCatalogService.resolveAssignableRole(scope, scopedRole, globalRole);
            if (resolved == null) {
                IdentityServiceError error = new IdentityServiceError.RoleNotFound(replacementRoleCode);
                throw new IdentityServiceException(error, "Role not found");
            }
            replacementRole = Optional.of(resolved);
        }

        AccessReplacementOutcome outcome = accessReplacementService.planReplacement(
                currentAssignments,
                command.userId(),
                scope,
                command.previousRoleCode(),
                replacementRole,
                ids::generateId,
                now
        );

        for (AccessAssignment retired : outcome.retiredAssignments()) {
            AccessAssignment savedRetired = assignments.save(retired);
            if (sessions != null) {
                sessions.revokeByAssignment(savedRetired.getId().getValue());
            }
        }

        if (outcome.activeAssignment() == null) {
            Optional<AccessAssignment> lastRetired = outcome.lastRetired();
            if (lastRetired.isPresent()) {
                return AccessAssignmentResult.from(lastRetired.get(), now);
            }
            return AccessAssignmentResult.revoked(
                    command.userId().getValue(),
                    scope.key().value(),
                    scope.scopeId()
            );
        }

        AccessAssignment active = outcome.activeAssignment();
        if (outcome.createdNewAssignment()) {
            active = assignments.save(active);
        }
        return AccessAssignmentResult.from(active, now);
    }

    private String normalizeOptionalCode(String roleCode) {
        if (roleCode == null || roleCode.isBlank()) {
            return null;
        }
        return roleCatalogService.normalizeRoleCode(roleCode);
    }
}
