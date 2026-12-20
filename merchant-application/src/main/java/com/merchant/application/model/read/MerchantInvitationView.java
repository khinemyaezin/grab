package com.merchant.application.model.read;

import java.time.Instant;

public record MerchantInvitationView(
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
