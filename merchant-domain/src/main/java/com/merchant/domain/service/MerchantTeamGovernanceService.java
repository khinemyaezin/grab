package com.merchant.domain.service;

import com.grab.framework.id.Id;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.MerchantMember;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.policy.MerchantOwnershipPolicy;
import com.merchant.domain.valueobject.MerchantRole;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public final class MerchantTeamGovernanceService {
    public static final Duration DEFAULT_INVITATION_TTL = Duration.ofDays(7);

    private final MerchantOwnershipPolicy ownershipPolicy = new MerchantOwnershipPolicy();

    public MerchantRole authorizeInvite(
            MerchantAccount merchant,
            Id actorId,
            Optional<MerchantMember> actorMember,
            MerchantRole targetRole
    ) {
        Objects.requireNonNull(merchant, "merchant is required");
        Objects.requireNonNull(actorId, "actorId is required");
        Objects.requireNonNull(targetRole, "targetRole is required");
        if (merchant.isApplicant(actorId)) {
            return MerchantRole.merchantAdmin();
        }
        MerchantMember activeActor = requireActiveMember(actorMember, actorId, "INVITE_MEMBER");
        if (!activeActor.canManage(targetRole)) {
            throw unauthorized(actorId, "INVITE_ROLE_" + targetRole.name());
        }
        return activeActor.getRole();
    }

    public MerchantRole authorizeInvitationCancellation(
            MerchantAccount merchant,
            Id actorId,
            Optional<MerchantMember> actorMember
    ) {
        Objects.requireNonNull(merchant, "merchant is required");
        Objects.requireNonNull(actorId, "actorId is required");
        if (merchant.isApplicant(actorId)) {
            return MerchantRole.merchantAdmin();
        }
        MerchantMember activeActor = requireActiveAdmin(actorMember, actorId, "CANCEL_INVITATION");
        return activeActor.getRole();
    }

    public void authorizeRoleChange(
            MerchantAccount merchant,
            Id actorId,
            Optional<MerchantMember> actorMember
    ) {
        Objects.requireNonNull(merchant, "merchant is required");
        Objects.requireNonNull(actorId, "actorId is required");
        if (merchant.isApplicant(actorId)) {
            return;
        }
        requireActiveAdmin(actorMember, actorId, "CHANGE_ROLE");
    }

    public void authorizeRoleChange(
            MerchantAccount merchant,
            Id actorId,
            Optional<MerchantMember> actorMember,
            MerchantMember targetMember
    ) {
        authorizeRoleChange(merchant, actorId, actorMember);
        ownershipPolicy.requireNotPrimaryOwnerModificationByOther(merchant, actorId, targetMember);
    }

    public void authorizeMemberRemoval(
            MerchantAccount merchant,
            Id actorId,
            Optional<MerchantMember> actorMember,
            MerchantMember targetMember
    ) {
        Objects.requireNonNull(merchant, "merchant is required");
        Objects.requireNonNull(actorId, "actorId is required");
        Objects.requireNonNull(targetMember, "targetMember is required");
        if (targetMember.isUser(actorId)) {
            return;
        }
        if (merchant.isApplicant(actorId)) {
            return;
        }
        MerchantMember activeActor = requireActiveMember(actorMember, actorId, "REMOVE_MEMBER");
        if (!activeActor.canManage(targetMember.getRole())) {
            throw unauthorized(actorId, "REMOVE_MEMBER_" + targetMember.getRole().name());
        }
        ownershipPolicy.requireNotPrimaryOwnerModificationByOther(merchant, actorId, targetMember);
    }

    public Instant resolveInvitationExpiration(Instant suppliedExpiresAt, Instant now) {
        Objects.requireNonNull(now, "now is required");
        if (suppliedExpiresAt == null) {
            return now.plus(DEFAULT_INVITATION_TTL);
        }
        if (!suppliedExpiresAt.isAfter(now)) {
            MerchantDomainError error = new MerchantDomainError.InvalidField("invitationExpiresAt");
            throw new MerchantDomainException(error, "Invitation expiration must be in the future");
        }
        return suppliedExpiresAt;
    }

    private static MerchantMember requireActiveMember(
            Optional<MerchantMember> actorMember,
            Id actorId,
            String operation
    ) {
        return actorMember
                .filter(MerchantMember::isActive)
                .orElseThrow(() -> unauthorized(actorId, operation));
    }

    private static MerchantMember requireActiveAdmin(
            Optional<MerchantMember> actorMember,
            Id actorId,
            String operation
    ) {
        MerchantMember active = requireActiveMember(actorMember, actorId, operation);
        if (!active.isAdmin()) {
            throw unauthorized(actorId, operation);
        }
        return active;
    }

    private static MerchantDomainException unauthorized(Id actorId, String operation) {
        MerchantDomainError error = new MerchantDomainError.UnauthorizedMemberOperation(
                actorId.getValue(),
                operation
        );
        return new MerchantDomainException(error, "Actor is not authorized for operation: " + operation);
    }
}
