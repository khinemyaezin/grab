package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response;

import java.time.Instant;

public record MerchantMemberResponse(
        String memberId,
        String merchantId,
        String userId,
        String email,
        String role,
        String status,
        String invitedBy,
        Instant invitationExpiresAt,
        Instant joinedAt,
        Instant createdAt,
        Instant updatedAt,
        long version
) {
    public MerchantMemberResponse(
            String memberId,
            String merchantId,
            String userId,
            String role,
            String status,
            String invitedBy,
            Instant invitationExpiresAt,
            Instant joinedAt,
            Instant createdAt,
            Instant updatedAt,
            long version
    ) {
        this(memberId, merchantId, userId, null, role, status, invitedBy, invitationExpiresAt, joinedAt, createdAt, updatedAt, version);
    }
}
