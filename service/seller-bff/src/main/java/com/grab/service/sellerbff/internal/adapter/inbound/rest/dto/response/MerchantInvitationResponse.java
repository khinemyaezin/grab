package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response;

import java.time.Instant;

public record MerchantInvitationResponse(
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
) {}
