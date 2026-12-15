package com.merchant.application.model.write;

import com.merchant.application.model.read.MerchantInvitationView;

import java.time.Instant;

public record MerchantInvitationResult(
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
    public static MerchantInvitationResult from(MerchantInvitationView view) {
        return new MerchantInvitationResult(
                view.memberId(),
                view.merchantId(),
                view.merchantDisplayName(),
                view.merchantType(),
                view.userId(),
                view.role(),
                view.status(),
                view.invitedBy(),
                view.invitationExpiresAt(),
                view.createdAt()
        );
    }
}
