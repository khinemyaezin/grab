package com.grab.service.contract.http.account.merchant;

import java.time.Instant;

public record MemberHttpResponse(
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
) {}
