package com.grab.service.contract.http.account.identity;

public record AccessInvitationHttpResponse(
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
}
