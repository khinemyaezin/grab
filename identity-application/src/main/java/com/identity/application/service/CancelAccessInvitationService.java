package com.identity.application.service;

import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.model.write.CancelAccessInvitationCommand;
import com.identity.application.port.inbound.CancelAccessInvitationUseCase;
import com.identity.application.port.outbound.ScopeOwnershipPort;
import com.identity.domain.aggregate.AccessInvitation;
import com.identity.domain.aggregate.SecurityCatalog;
import com.identity.domain.port.outbound.AccessInvitationRepository;
import com.identity.domain.port.outbound.SecurityCatalogRepository;
import com.identity.domain.service.AccessInvitationDomainService;
import com.identity.domain.valueobject.AccessScope;
import com.identity.domain.valueobject.ScopeHierarchy;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CancelAccessInvitationService implements CancelAccessInvitationUseCase {
    private final SecurityCatalogRepository catalogs;
    private final AccessInvitationRepository invitations;
    private final AccessInvitationDomainService invitationDomainService;
    private final ScopeOwnershipPort scopeOwnershipPort;

    @Override
    public AccessInvitationResult execute(CancelAccessInvitationCommand command) {
        AccessInvitation invitation = invitations.findById(command.invitationId()).orElseThrow(() ->
                new IdentityServiceException(
                        new IdentityServiceError.AccessInvitationNotFound(),
                        "Access invitation not found"
                )
        );
        SecurityCatalog catalog = catalogs.loadForUpdate();
        ScopeHierarchy hierarchy = catalog.hierarchy();
        AccessScope actorScope = AccessScope.from(command.actorScopeKey(), command.actorScopeId());
        ScopeOwnershipGuard.requireOwnedIfCrossScope(scopeOwnershipPort, actorScope, invitation.getScope());
        invitationDomainService.cancelInvitation(invitation, actorScope, hierarchy);
        AccessInvitation saved = invitations.save(invitation);
        return AccessInvitationResult.from(saved, null);
    }
}
