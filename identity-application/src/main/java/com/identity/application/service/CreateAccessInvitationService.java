package com.identity.application.service;

import com.grab.framework.id.IdGenerator;
import com.identity.domain.valueobject.ScopeHierarchy;
import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.model.write.CreateAccessInvitationCommand;
import com.identity.application.port.inbound.CreateAccessInvitationUseCase;
import com.identity.domain.aggregate.AccessInvitation;
import com.identity.domain.aggregate.Role;
import com.identity.domain.aggregate.SecurityCatalog;
import com.identity.domain.aggregate.User;
import com.identity.domain.policy.RoleDelegationPolicy;
import com.identity.domain.port.outbound.AccessInvitationRepository;
import com.identity.domain.port.outbound.RoleRepository;
import com.identity.domain.port.outbound.SecurityCatalogRepository;
import com.identity.domain.port.outbound.UserRepository;
import com.identity.domain.service.InvitationTokenService;
import com.identity.domain.valueobject.AccessScope;
import com.identity.domain.valueobject.Email;
import lombok.RequiredArgsConstructor;

import java.time.Instant;

@RequiredArgsConstructor
public class CreateAccessInvitationService implements CreateAccessInvitationUseCase {
    private final SecurityCatalogRepository catalogs;
    private final RoleRepository roles;
    private final UserRepository users;
    private final AccessInvitationRepository invitations;
    private final RoleDelegationPolicy delegationPolicy;
    private final InvitationTokenService invitationTokens;
    private final IdGenerator ids;

    @Override
    public AccessInvitationResult execute(CreateAccessInvitationCommand command) {
        Role role = roles.findByCode(command.roleCode()).orElseThrow(() ->
                new IdentityServiceException(
                        new IdentityServiceError.RoleNotFound(command.roleCode()),
                        "Role not found"
                )
        );
        role.requireAssignable();
        User inviter = users.findById(command.invitedBy()).orElseThrow(() ->
                new IdentityServiceException(
                        new IdentityServiceError.UserNotFound(command.invitedBy().getValue()),
                        "Inviting user not found"
                )
        );
        AccessScope scope = AccessScope.from(command.scopeKey(), command.scopeId());
        SecurityCatalog catalog = catalogs.loadForUpdate();
        ScopeHierarchy hierarchy = catalog.hierarchy();
        AccessScope actorScope = AccessScope.from(command.actorScopeKey(), command.actorScopeId());
        actorScope.requireEncompasses(scope, hierarchy);
        delegationPolicy.requireCanDelegate(command.actorRoleCodes(), command.roleCode());
        Email inviteeEmail = new Email(command.inviteeEmail());
        Instant now = Instant.now();
        if (invitations.existsPending(inviteeEmail, scope, now)) {
            throw new IdentityServiceException(
                    new IdentityServiceError.AccessInvitationExists(
                            inviteeEmail.value(),
                            scope.key().value(),
                            scope.scopeId()
                    ),
                    "Pending access invitation already exists for this email and scope"
            );
        }
        String acceptanceToken = invitationTokens.generate();
        String tokenHash = invitationTokens.hash(acceptanceToken);
        AccessInvitation created = AccessInvitation.create(
                ids.generateId(),
                inviteeEmail,
                command.roleCode(),
                scope,
                tokenHash,
                command.invitedBy(),
                inviter.getEmail(),
                command.expiresAt()
        );
        AccessInvitation saved = invitations.save(created);
        return AccessInvitationResult.from(saved, acceptanceToken);
    }
}
