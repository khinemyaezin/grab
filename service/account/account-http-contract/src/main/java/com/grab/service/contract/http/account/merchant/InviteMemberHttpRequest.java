package com.grab.service.contract.http.account.merchant;

import java.time.Instant;

public record InviteMemberHttpRequest(
        String merchantId,
        String actorId,
        String targetUserId,
        String targetEmail,
        String role,
        Instant expiresAt
) {
    public InviteMemberHttpRequest(
            String merchantId,
            String actorId,
            String targetUserId,
            String role,
            Instant expiresAt
    ) {
        this(merchantId, actorId, targetUserId, null, role, expiresAt);
    }
}
