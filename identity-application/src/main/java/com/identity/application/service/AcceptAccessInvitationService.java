package com.identity.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.model.write.AcceptAccessInvitationCommand;
import com.identity.application.model.write.AccessAssignmentResult;
import com.identity.application.port.inbound.AcceptAccessInvitationUseCase;
import com.identity.domain.aggregate.AccessAssignment;
import com.identity.domain.aggregate.AccessInvitation;
import com.identity.domain.aggregate.Role;
import com.identity.domain.aggregate.SecurityCatalog;
import com.identity.domain.aggregate.User;
import com.identity.domain.policy.impl.RoleAdministrationPolicy;
import com.identity.domain.port.outbound.AccessAssignmentRepository;
import com.identity.domain.port.outbound.AccessInvitationRepository;
import com.identity.domain.port.outbound.RoleRepository;
import com.identity.domain.port.outbound.SecurityCatalogRepository;
import com.identity.domain.port.outbound.SessionStore;
import com.identity.domain.port.outbound.UserRepository;
import com.identity.domain.service.InvitationTokenService;
import com.identity.domain.valueobject.AccessScope;
import com.identity.domain.valueobject.Email;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Optional;

@RequiredArgsConstructor
public class AcceptAccessInvitationService implements AcceptAccessInvitationUseCase {
    private final SecurityCatalogRepository catalogs;
    private final AccessInvitationRepository invitations;
    private final AccessAssignmentRepository assignments;
    private final RoleRepository roles;
    private final InvitationTokenService invitationTokens;
    private final IdGenerator ids;
    private final UserRepository users;
    private final SessionStore sessions;

    @Override
    public AccessAssignmentResult execute(AcceptAccessInvitationCommand command) {
        AccessInvitation invitation = resolveInvitation(command);
        requireExpectedScope(invitation, command.expectedScopeKey(), command.expectedScopeId());
        Optional<User> userLookup = users.findByIdForUpdate(command.userId());
        if (userLookup.isEmpty()) {
            userLookup = users.findById(command.userId());
        }
        User user = userLookup.orElseThrow(() -> new IdentityServiceException(
                new IdentityServiceError.UserNotFound(command.userId().getValue()),
                "User not found"
        ));
        SecurityCatalog catalog = catalogs.loadForUpdate();
        catalog.requireEffectiveScope(invitation.getScope().key().value());
        Instant now = Instant.now();
        Email acceptorEmail = resolveAcceptorEmail(command.userEmail(), user);
        invitation.accept(command.userId(), acceptorEmail, now);
        String invitedRoleCode = invitation.getRoleCode();
        AccessScope invitationScope = invitation.getScope();
        Optional<Role> resolvedRole = roles.findByCodeAndScope(invitedRoleCode, invitationScope)
                .or(() -> roles.findByCode(invitedRoleCode));
        if (resolvedRole.isEmpty()) {
            IdentityServiceError error = new IdentityServiceError.RoleNotFound(invitedRoleCode);
            throw new IdentityServiceException(error, "Role not found");
        }
        Role role = resolvedRole.get();
        role.requireAssignableTo(invitationScope);
        if (assignments.existsCurrent(
                command.userId(),
                invitation.getRoleCode(),
                invitation.getScope()
        )) {
            throw new IdentityServiceException(
                    new IdentityServiceError.AccessAssignmentExists(
                            command.userId().getValue(), invitation.getRoleCode(), invitation.getScope().scopeId()
                    ),
                    "Access assignment already exists"
            );
        }
        AccessAssignment createdAssignment = AccessAssignment.create(
                ids.generateId(),
                command.userId(),
                invitation.getRoleCode(),
                invitation.getScope(),
                invitation.getInvitedBy(),
                null
        );
        AccessAssignment saved = assignments.save(createdAssignment);
        String roleCode = invitation.getRoleCode();
        if (RoleAdministrationPolicy.requiresSessionRevocation(roleCode)) {
            user.invalidateAuthenticationSessions();
            users.save(user);
            Id userId = user.getId();
            String userIdValue = userId.getValue();
            sessions.revokeAll(userIdValue);
        }
        invitations.save(invitation);
        return AccessAssignmentResult.from(saved);
    }

    private AccessInvitation resolveInvitation(AcceptAccessInvitationCommand command) {
        String token = command.acceptanceToken();
        if (token != null && !token.isBlank()) {
            String tokenHash = invitationTokens.hash(token);
            return invitations.findByTokenHash(tokenHash)
                    .orElseThrow(this::invitationNotFound);
        }
        Id invitationId = command.invitationId();
        if (invitationId != null) {
            return invitations.findById(invitationId)
                    .orElseThrow(this::invitationNotFound);
        }
        throw invitationNotFound();
    }

    private void requireExpectedScope(AccessInvitation invitation, String expectedScopeKey, String expectedScopeId) {
        if (expectedScopeKey == null || expectedScopeKey.isBlank()
                || expectedScopeId == null || expectedScopeId.isBlank()) {
            return;
        }
        AccessScope actual = invitation.getScope();
        boolean keyMatches = actual.key().value().equalsIgnoreCase(expectedScopeKey.trim());
        boolean idMatches = actual.scopeId().equals(expectedScopeId.trim());
        if (!keyMatches || !idMatches) {
            throw invitationNotFound();
        }
    }

    private Email resolveAcceptorEmail(String suppliedEmail, User user) {
        if (suppliedEmail != null && !suppliedEmail.isBlank()) {
            return new Email(suppliedEmail);
        }
        return user.getEmail();
    }

    private IdentityServiceException invitationNotFound() {
        return new IdentityServiceException(
                new IdentityServiceError.AccessInvitationNotFound(),
                "Access invitation not found"
        );
    }
}
