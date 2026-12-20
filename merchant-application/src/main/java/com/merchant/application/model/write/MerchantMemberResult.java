package com.merchant.application.model.write;

import com.merchant.application.model.read.MerchantMemberView;
import com.merchant.domain.aggregate.MerchantMember;

import java.time.Instant;

public record MerchantMemberResult(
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
        long version,
        String accessProvisioningStatus,
        String accessProvisioningError
) {
    public MerchantMemberResult(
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
        this(memberId, merchantId, userId, null, role, status, invitedBy, invitationExpiresAt, joinedAt, createdAt, updatedAt, version, null, null);
    }

    public static MerchantMemberResult from(MerchantMember member) {
        return from(member, null);
    }

    public static MerchantMemberResult from(MerchantMember member, String email) {
        return new MerchantMemberResult(
                member.getId().getValue(),
                member.getMerchantId().getValue(),
                member.getUserId().getValue(),
                email,
                member.getRole().name(),
                member.getStatus().name(),
                member.getInvitedBy() == null ? null : member.getInvitedBy().getValue(),
                member.getInvitationExpiresAt(),
                member.getJoinedAt(),
                member.getCreatedAt(),
                member.getUpdatedAt(),
                member.getVersion(),
                member.getAccessProvisioningStatus() == null ? null : member.getAccessProvisioningStatus().name(),
                member.getAccessProvisioningError()
        );
    }

    public static MerchantMemberResult from(MerchantMemberView view) {
        return from(view, view.email());
    }

    public static MerchantMemberResult from(MerchantMemberView view, String resolvedEmail) {
        return new MerchantMemberResult(
                view.memberId(),
                view.merchantId(),
                view.userId(),
                resolvedEmail,
                view.role(),
                view.status(),
                view.invitedBy(),
                view.invitationExpiresAt(),
                view.joinedAt(),
                view.createdAt(),
                view.updatedAt(),
                view.version(),
                view.accessProvisioningStatus(),
                view.accessProvisioningError()
        );
    }
}
