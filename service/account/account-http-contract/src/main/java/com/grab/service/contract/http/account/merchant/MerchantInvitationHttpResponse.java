package com.grab.service.contract.http.account.merchant;

import java.time.Instant;

public record MerchantInvitationHttpResponse(
        String memberId,
        String merchantId,
        String merchantDisplayName,
        String merchantType,
        String userId,
        String role,
        String status,
        String invitedBy,
        Instant invitationExpiresAt,
        Instant createdAt
) {
}
