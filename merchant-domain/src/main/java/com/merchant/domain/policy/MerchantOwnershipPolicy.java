package com.merchant.domain.policy;

import com.grab.framework.id.Id;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.MerchantMember;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;

import java.util.Objects;

public class MerchantOwnershipPolicy {

    public void requireNotSoleAdmin(MerchantMember member, long activeAdminCount) {
        Objects.requireNonNull(member, "member is required");

        if (!member.isAdmin() || !member.getStatus().isActive()) {
            return;
        }

        if (activeAdminCount <= 1) {
            Id merchantId = member.getMerchantId();
            String merchantIdValue = merchantId.getValue();
            Id memberId = member.getId();
            String memberIdValue = memberId.getValue();
            MerchantDomainError error = new MerchantDomainError.CannotDemoteSoleAdmin(
                    merchantIdValue,
                    memberIdValue
            );
            throw new MerchantDomainException(
                    error,
                    "Cannot demote or remove the sole active admin of merchant " + merchantIdValue
            );
        }
    }

    public void requireNotPrimaryOwnerModificationByOther(
            MerchantAccount merchant,
            Id actorId,
            MerchantMember targetMember
    ) {
        Objects.requireNonNull(merchant, "merchant is required");
        Objects.requireNonNull(actorId, "actorId is required");
        Objects.requireNonNull(targetMember, "targetMember is required");
        Id targetUserId = targetMember.getUserId();
        boolean targetIsOwner = merchant.isApplicant(targetUserId);
        boolean actorIsOwner = merchant.isApplicant(actorId);
        if (targetIsOwner && !actorIsOwner) {
            Id merchantId = merchant.getId();
            String merchantIdValue = merchantId.getValue();
            Id memberId = targetMember.getId();
            String memberIdValue = memberId.getValue();
            MerchantDomainError error = new MerchantDomainError.CannotModifyPrimaryOwner(
                    merchantIdValue,
                    memberIdValue
            );
            throw new MerchantDomainException(
                    error,
                    "Primary store owner cannot be demoted or removed by another admin"
            );
        }
    }
}
