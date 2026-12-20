package com.grab.service.contract.http.account.merchant;

import java.time.Instant;

public record InviteMemberHttpRequest(
        String merchantId,
        String actorId,
        String targetUserId,
        String targetEmail,
        String role,
        Instant expiresAt,
        String scopeKey,
        String scopeId
) {
}
