package com.identity.application.service;

import com.grab.framework.id.IdGenerator;
import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.model.write.CreateAccessInvitationCommand;
import com.identity.application.port.inbound.CreateAccessInvitationUseCase;
import com.identity.application.port.outbound.ScopeOwnershipPort;
import com.identity.domain.aggregate.AccessInvitation;
import com.identity.domain.aggregate.Role;
import com.identity.domain.aggregate.SecurityCatalog;
import com.identity.domain.aggregate.User;
import com.identity.domain.port.outbound.AccessInvitationRepository;
import com.identity.domain.port.outbound.RoleRepository;
import com.identity.domain.port.outbound.SecurityCatalogRepository;
import com.identity.domain.port.outbound.UserRepository;
import com.identity.domain.service.AccessInvitationDomainService;
import com.identity.domain.service.InvitationTokenService;
import com.identity.domain.service.RoleCatalogDomainService;
import com.identity.domain.valueobject.AccessScope;
import com.identity.domain.valueobject.Email;
import com.identity.domain.valueobject.ScopeHierarchy;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Optional;

@RequiredArgsConstructor
public class CreateAccessInvitationService implements CreateAccessInvitationUseCase {
    private final SecurityCatalogRepository catalogs;
    private final RoleRepository roles;
    private final UserRepository users;
    private final AccessInvitationRepository invitations;
    private final InvitationTokenService invitationTokens;
    private final IdGenerator ids;
    private final RoleCatalogDomainService roleCatalogService;
    private final AccessInvitationDomainService invitationDomainService;
    private final ScopeOwnershipPort scopeOwnershipPort;

    @Override
    public AccessInvitationResult execute(CreateAccessInvitationCommand command) {
        AccessScope targetScope = AccessScope.from(command.scopeKey(), command.scopeId());
        String requestedRoleCode = command.roleCode();
        Optional<Role> scopedRole = roles.findByCodeAndScope(requestedRoleCode, targetScope);
        Optional<Role> globalRole = scopedRole.isPresent() ? Optional.empty() : roles.findByCode(requestedRoleCode);
        Role role = roleCatalogService.resolveAssignableRole(targetScope, scopedRole, globalRole);
        if (role == null) {
            IdentityServiceError error = new IdentityServiceError.RoleNotFound(requestedRoleCode);
            throw new IdentityServiceException(error, "Role not found");
        }
        User inviter = users.findById(command.invitedBy()).orElseThrow(() ->
                new IdentityServiceException(
                        new IdentityServiceError.UserNotFound(command.invitedBy().getValue()),
                        "Inviting user not found"
                )
        );
        SecurityCatalog catalog = catalogs.loadForUpdate();
        ScopeHierarchy hierarchy = catalog.hierarchy();
        AccessScope actorScope = AccessScope.from(command.actorScopeKey(), command.actorScopeId());
        ScopeOwnershipGuard.requireOwnedIfCrossScope(scopeOwnershipPort, actorScope, targetScope);
        Email inviteeEmail = new Email(command.inviteeEmail());
        Instant now = Instant.now();
        if (invitations.existsPending(inviteeEmail, targetScope, now)) {
            IdentityServiceError error = new IdentityServiceError.AccessInvitationExists(
                    inviteeEmail.value(),
                    targetScope.key().value(),
                    targetScope.scopeId()
            );
            throw new IdentityServiceException(
                    error,
                    "Pending access invitation already exists for this email and scope"
            );
        }
        String acceptanceToken = invitationTokens.generate();
        String tokenHash = invitationTokens.hash(acceptanceToken);
        AccessInvitation created = invitationDomainService.createInvitation(
                ids.generateId(),
                inviteeEmail,
                role,
                targetScope,
                inviter,
                actorScope,
                hierarchy,
                tokenHash,
                command.expiresAt(),
                now
        );
        AccessInvitation saved = invitations.save(created);
        return AccessInvitationResult.from(saved, acceptanceToken);
    }
}
