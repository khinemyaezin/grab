package com.identity.application.service;

import com.grab.framework.id.Id;
import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.model.write.DeclineAccessInvitationCommand;
import com.identity.application.port.inbound.DeclineAccessInvitationUseCase;
import com.identity.domain.aggregate.AccessInvitation;
import com.identity.domain.aggregate.User;
import com.identity.domain.port.outbound.AccessInvitationRepository;
import com.identity.domain.port.outbound.UserRepository;
import com.identity.domain.service.AccessInvitationDomainService;
import com.identity.domain.valueobject.Email;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Optional;

@RequiredArgsConstructor
public class DeclineAccessInvitationService implements DeclineAccessInvitationUseCase {
    private final AccessInvitationRepository invitations;
    private final UserRepository users;
    private final AccessInvitationDomainService invitationDomainService;

    @Override
    public AccessInvitationResult execute(DeclineAccessInvitationCommand command) {
        Id invitationId = command.invitationId();
        Optional<AccessInvitation> foundInvitation = invitations.findById(invitationId);
        AccessInvitation invitation = foundInvitation.orElseThrow(this::invitationNotFound);
        Id userId = command.userId();
        Optional<User> foundUser = users.findById(userId);
        User user = foundUser.orElseThrow(() -> userNotFound(userId));
        String suppliedEmailRaw = command.userEmail();
        Email suppliedEmail = suppliedEmailRaw == null || suppliedEmailRaw.isBlank()
                ? null
                : new Email(suppliedEmailRaw);
        Instant now = Instant.now();
        invitationDomainService.declineInvitation(invitation, user, suppliedEmail, now);
        AccessInvitation saved = invitations.save(invitation);
        return AccessInvitationResult.from(saved, null);
    }

    private IdentityServiceException invitationNotFound() {
        IdentityServiceError error = new IdentityServiceError.AccessInvitationNotFound();
        return new IdentityServiceException(error, "Access invitation not found");
    }

    private IdentityServiceException userNotFound(Id userId) {
        String userIdValue = userId.getValue();
        IdentityServiceError error = new IdentityServiceError.UserNotFound(userIdValue);
        return new IdentityServiceException(error, "User not found");
    }
}
