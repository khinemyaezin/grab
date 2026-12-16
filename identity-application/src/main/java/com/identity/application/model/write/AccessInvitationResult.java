package com.identity.application.model.write;

import com.identity.application.model.read.AccessInvitationView;
import com.identity.domain.aggregate.AccessInvitation;

public record AccessInvitationResult(
        String id,
        String inviteeEmail,
        String roleCode,
        String scopeKey,
        String scopeId,
        String status,
        String invitedBy,
        String expiresAt,
        String createdAt,
        String acceptanceToken
) {
    public static AccessInvitationResult from(AccessInvitation saved, String acceptanceToken) {
        return new AccessInvitationResult(
                saved.getId().getValue(),
                saved.getInviteeEmail().value(),
                saved.getRoleCode(),
                saved.getScope().key().value(),
                saved.getScope().scopeId(),
                saved.getStatus().name(),
                saved.getInvitedBy().getValue(),
                saved.getExpiresAt().toString(),
                saved.getCreatedAt().toString(),
                acceptanceToken
        );
    }

    public static AccessInvitationResult from(AccessInvitationView view) {
        String expiresAtValue = view.expiresAt() == null ? null : view.expiresAt().toString();
        String createdAtValue = view.createdAt() == null ? null : view.createdAt().toString();
        return new AccessInvitationResult(
                view.id(),
                view.inviteeEmail(),
                view.roleCode(),
                view.scopeKey(),
                view.scopeId(),
                view.status(),
                view.invitedBy(),
                expiresAtValue,
                createdAtValue,
                null
        );
    }
}
