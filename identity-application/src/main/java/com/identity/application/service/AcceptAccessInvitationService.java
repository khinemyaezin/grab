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
import com.identity.domain.port.outbound.AccessAssignmentRepository;
import com.identity.domain.port.outbound.AccessInvitationRepository;
import com.identity.domain.port.outbound.RoleRepository;
import com.identity.domain.port.outbound.SecurityCatalogRepository;
import com.identity.domain.port.outbound.SessionStore;
import com.identity.domain.port.outbound.UserRepository;
import com.identity.domain.service.AccessInvitationDomainService;
import com.identity.domain.service.InvitationTokenService;
import com.identity.domain.service.RoleCatalogDomainService;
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
    private final RoleCatalogDomainService roleCatalogService;
    private final AccessInvitationDomainService invitationDomainService;

    @Override
    public AccessAssignmentResult execute(AcceptAccessInvitationCommand command) {
        AccessInvitation invitation = resolveInvitation(command);
        AccessScope expectedScope = buildExpectedScope(command.expectedScopeKey(), command.expectedScopeId());
        if (!invitation.matchesScope(expectedScope)) {
            throw invitationNotFound();
        }
        Optional<User> userLookup = users.findByIdForUpdate(command.userId());
        if (userLookup.isEmpty()) {
            userLookup = users.findById(command.userId());
        }
        User user = userLookup.orElseThrow(() -> new IdentityServiceException(
                new IdentityServiceError.UserNotFound(command.userId().getValue()),
                "User not found"
        ));
        SecurityCatalog catalog = catalogs.loadForUpdate();
        String invitedRoleCode = invitation.getRoleCode();
        AccessScope invitationScope = invitation.getScope();
        Optional<Role> scopedRole = roles.findByCodeAndScope(invitedRoleCode, invitationScope);
        Optional<Role> globalRole = scopedRole.isPresent() ? Optional.empty() : roles.findByCode(invitedRoleCode);
        Role role = roleCatalogService.resolveAssignableRole(invitationScope, scopedRole, globalRole);
        if (role == null) {
            IdentityServiceError error = new IdentityServiceError.RoleNotFound(invitedRoleCode);
            throw new IdentityServiceException(error, "Role not found");
        }
        if (assignments.existsCurrent(command.userId(), invitedRoleCode, invitationScope)) {
            IdentityServiceError error = new IdentityServiceError.AccessAssignmentExists(
                    command.userId().getValue(),
                    invitedRoleCode,
                    invitationScope.scopeId()
            );
            throw new IdentityServiceException(error, "Access assignment already exists");
        }
        Email suppliedEmail = command.userEmail() == null || command.userEmail().isBlank()
                ? null
                : new Email(command.userEmail());
        AccessAssignment createdAssignment = invitationDomainService.acceptInvitation(
                invitation,
                ids.generateId(),
                user,
                suppliedEmail,
                role,
                catalog,
                Instant.now()
        );
        AccessAssignment saved = assignments.save(createdAssignment);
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

    private static AccessScope buildExpectedScope(String expectedScopeKey, String expectedScopeId) {
        if (expectedScopeKey == null || expectedScopeKey.isBlank()
                || expectedScopeId == null || expectedScopeId.isBlank()) {
            return null;
        }
        return AccessScope.from(expectedScopeKey, expectedScopeId);
    }

    private IdentityServiceException invitationNotFound() {
        return new IdentityServiceException(
                new IdentityServiceError.AccessInvitationNotFound(),
                "Access invitation not found"
        );
    }
}
