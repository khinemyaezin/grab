package com.identity.application.service;

import com.grab.framework.id.Id;
import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.model.write.ResendAccessInvitationCommand;
import com.identity.application.port.inbound.ResendAccessInvitationUseCase;
import com.identity.application.port.outbound.ScopeOwnershipPort;
import com.identity.domain.aggregate.AccessInvitation;
import com.identity.domain.aggregate.SecurityCatalog;
import com.identity.domain.port.outbound.AccessInvitationRepository;
import com.identity.domain.port.outbound.SecurityCatalogRepository;
import com.identity.domain.service.AccessInvitationDomainService;
import com.identity.domain.service.InvitationTokenService;
import com.identity.domain.valueobject.AccessScope;
import com.identity.domain.valueobject.ScopeHierarchy;
import lombok.RequiredArgsConstructor;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@RequiredArgsConstructor
public class ResendAccessInvitationService implements ResendAccessInvitationUseCase {
    private static final Duration DEFAULT_TTL = Duration.ofDays(7);

    private final SecurityCatalogRepository catalogs;
    private final AccessInvitationRepository invitations;
    private final InvitationTokenService invitationTokens;
    private final AccessInvitationDomainService invitationDomainService;
    private final ScopeOwnershipPort scopeOwnershipPort;

    @Override
    public AccessInvitationResult execute(ResendAccessInvitationCommand command) {
        Id invitationId = command.invitationId();
        Optional<AccessInvitation> found = invitations.findById(invitationId);
        AccessInvitation invitation = found.orElseThrow(this::invitationNotFound);
        SecurityCatalog catalog = catalogs.loadForUpdate();
        ScopeHierarchy hierarchy = catalog.hierarchy();
        AccessScope actorScope = AccessScope.from(command.actorScopeKey(), command.actorScopeId());
        AccessScope invitationScope = invitation.getScope();
        ScopeOwnershipGuard.requireOwnedIfCrossScope(scopeOwnershipPort, actorScope, invitationScope);
        Instant now = Instant.now();
        Instant suppliedExpiresAt = command.expiresAt();
        Instant nextExpiresAt = suppliedExpiresAt != null ? suppliedExpiresAt : now.plus(DEFAULT_TTL);
        String newToken = invitationTokens.generate();
        String newTokenHash = invitationTokens.hash(newToken);
        invitationDomainService.resendInvitation(invitation, actorScope, hierarchy, newTokenHash, nextExpiresAt, now);
        AccessInvitation saved = invitations.save(invitation);
        return AccessInvitationResult.from(saved, newToken);
    }

    private IdentityServiceException invitationNotFound() {
        IdentityServiceError error = new IdentityServiceError.AccessInvitationNotFound();
        return new IdentityServiceException(error, "Access invitation not found");
    }
}
