package com.merchant.domain.aggregate;

import com.grab.framework.domain.AggregateRoot;
import com.grab.framework.id.Id;
import com.merchant.domain.enums.AccessProvisioningStatus;
import com.merchant.domain.enums.MemberStatus;
import com.merchant.domain.event.MerchantMemberCreatedEvent;
import com.merchant.domain.event.MerchantMemberRemovedEvent;
import com.merchant.domain.event.MerchantMemberRoleChangedEvent;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.valueobject.MerchantRole;
import lombok.Getter;

import java.time.Instant;
import java.util.Objects;

@Getter
public class MerchantMember extends AggregateRoot<Id> {
    private final Id merchantId;
    private final Id userId;
    private MerchantRole role;
    private MemberStatus status;
    private Id invitedBy;
    private Instant invitationExpiresAt;
    private Instant joinedAt;
    private final Instant createdAt;
    private Instant updatedAt;
    private final long version;
    private AccessProvisioningStatus accessProvisioningStatus;
    private String accessProvisioningError;

    public MerchantMember(
            Id id,
            Id merchantId,
            Id userId,
            MerchantRole role,
            MemberStatus status,
            Id invitedBy,
            Instant invitationExpiresAt,
            Instant joinedAt,
            Instant createdAt,
            Instant updatedAt,
            long version
    ) {
        this(
                id,
                merchantId,
                userId,
                role,
                status,
                invitedBy,
                invitationExpiresAt,
                joinedAt,
                createdAt,
                updatedAt,
                version,
                AccessProvisioningStatus.ACTIVE,
                null
        );
    }

    public MerchantMember(
            Id id,
            Id merchantId,
            Id userId,
            MerchantRole role,
            MemberStatus status,
            Id invitedBy,
            Instant invitationExpiresAt,
            Instant joinedAt,
            Instant createdAt,
            Instant updatedAt,
            long version,
            AccessProvisioningStatus accessProvisioningStatus,
            String accessProvisioningError
    ) {
        super(id);
        this.merchantId = Objects.requireNonNull(merchantId, "merchantId is required");
        this.userId = Objects.requireNonNull(userId, "userId is required");
        this.role = Objects.requireNonNull(role, "role is required");
        this.status = Objects.requireNonNull(status, "status is required");
        this.invitedBy = invitedBy;
        this.invitationExpiresAt = invitationExpiresAt;
        this.joinedAt = joinedAt;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt is required");
        this.version = version;
        this.accessProvisioningStatus = accessProvisioningStatus != null
                ? accessProvisioningStatus
                : AccessProvisioningStatus.ACTIVE;
        this.accessProvisioningError = accessProvisioningError;
    }

    public static MerchantMember createAdmin(Id id, Id merchantId, Id userId, Instant now) {
        MerchantRole adminRole = MerchantRole.merchantAdmin();
        return activateFromInvitation(id, merchantId, userId, adminRole, null, now);
    }

    public static MerchantMember activateFromInvitation(
            Id id,
            Id merchantId,
            Id userId,
            MerchantRole role,
            Id invitedBy,
            Instant now
    ) {
        MerchantRole requiredRole = Objects.requireNonNull(role, "role is required");
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        MerchantMember member = new MerchantMember(
                id,
                merchantId,
                userId,
                requiredRole,
                MemberStatus.ACTIVE,
                invitedBy,
                null,
                requiredNow,
                requiredNow,
                requiredNow,
                0,
                AccessProvisioningStatus.ACTIVE,
                null
        );
        member.recordCreatedEvent(1, requiredNow);
        return member;
    }

    public void activateFromInvitation(
            MerchantRole newRole,
            Id newInvitedBy,
            Instant now
    ) {
        if (status == MemberStatus.ACTIVE) {
            return;
        }
        MerchantRole requiredRole = Objects.requireNonNull(newRole, "role is required");
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        if (status == MemberStatus.REMOVED || status == MemberStatus.INVITED) {
            this.role = requiredRole;
            this.status = MemberStatus.ACTIVE;
            this.invitedBy = newInvitedBy;
            this.invitationExpiresAt = null;
            this.joinedAt = requiredNow;
            this.updatedAt = requiredNow;
            this.accessProvisioningStatus = AccessProvisioningStatus.ACTIVE;
            this.accessProvisioningError = null;
            recordCreatedEvent(version + 1, requiredNow);
            return;
        }
        MerchantDomainError error = new MerchantDomainError.InvalidMemberStatusTransition(
                status.name(),
                MemberStatus.ACTIVE.name()
        );
        throw new MerchantDomainException(error, "Member cannot be activated from status " + status);
    }

    public void requireBelongsTo(Id expectedMerchantId) {
        if (!merchantId.equals(expectedMerchantId)) {
            String expectedValue = expectedMerchantId == null ? "" : expectedMerchantId.getValue();
            MerchantDomainError error = new MerchantDomainError.ApplicantAccessForbidden(expectedValue);
            throw new MerchantDomainException(error, "Member does not belong to specified merchant");
        }
    }

    public void requireNotActive() {
        if (status == MemberStatus.ACTIVE) {
            MerchantDomainError error = new MerchantDomainError.DuplicateMerchantMember(
                    merchantId.getValue(),
                    userId.getValue()
            );
            throw new MerchantDomainException(error, "User is already a member of this merchant");
        }
    }

    public void changeRole(MerchantRole newRole, long activeAdminCount, Instant now) {
        MerchantRole requiredRole = Objects.requireNonNull(newRole, "newRole is required");
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        if (status != MemberStatus.ACTIVE) {
            MerchantDomainError error = new MerchantDomainError.InvalidMemberStatusTransition(
                    status.name(),
                    "CHANGE_ROLE"
            );
            throw new MerchantDomainException(error, "Cannot change role of a member that is not ACTIVE");
        }
        if (this.role.equals(requiredRole)) {
            return;
        }
        if (isAdmin() && !requiredRole.isAdmin()) {
            requireNotSoleAdmin(activeAdminCount);
        }
        MerchantRole previousRole = this.role;
        this.role = requiredRole;
        this.updatedAt = requiredNow;
        String memberIdValue = getId().getValue();
        String merchantIdValue = merchantId.getValue();
        String userIdValue = userId.getValue();
        MerchantMemberRoleChangedEvent event = new MerchantMemberRoleChangedEvent(
                memberIdValue,
                merchantIdValue,
                userIdValue,
                previousRole.name(),
                requiredRole.name(),
                version + 1,
                requiredNow
        );
        addEvent(event);
    }

    public void remove(long activeAdminCount, Instant now) {
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        if (status == MemberStatus.REMOVED) {
            return;
        }
        if (isActive() && isAdmin()) {
            requireNotSoleAdmin(activeAdminCount);
        }
        this.status = MemberStatus.REMOVED;
        this.updatedAt = requiredNow;
        String memberIdValue = getId().getValue();
        String merchantIdValue = merchantId.getValue();
        String userIdValue = userId.getValue();
        MerchantMemberRemovedEvent event = new MerchantMemberRemovedEvent(
                memberIdValue,
                merchantIdValue,
                userIdValue,
                role.name(),
                version + 1,
                requiredNow
        );
        addEvent(event);
    }

    public void recordProvisioningSuccess(long expectedVersion, Instant now) {
        if (status == MemberStatus.REMOVED || version != expectedVersion) {
            return;
        }
        this.accessProvisioningStatus = AccessProvisioningStatus.ACTIVE;
        this.accessProvisioningError = null;
        this.updatedAt = now != null ? now : Instant.now();
    }

    public void recordProvisioningFailure(String errorCode, long expectedVersion, Instant now) {
        if (status == MemberStatus.REMOVED || version != expectedVersion) {
            return;
        }
        this.accessProvisioningStatus = AccessProvisioningStatus.FAILED;
        this.accessProvisioningError = errorCode;
        this.updatedAt = now != null ? now : Instant.now();
    }

    public boolean isUser(Id candidateUserId) {
        return userId.equals(candidateUserId);
    }

    public boolean canManage(MerchantRole targetRole) {
        return isActive() && role.canManage(targetRole);
    }

    public boolean isAdmin() {
        return role.isAdmin();
    }

    public boolean isInvited() {
        return status == MemberStatus.INVITED;
    }

    public boolean isActive() {
        return status == MemberStatus.ACTIVE;
    }

    public boolean isRemoved() {
        return status == MemberStatus.REMOVED;
    }

    public boolean isAccessPending() {
        return accessProvisioningStatus == AccessProvisioningStatus.PENDING;
    }

    public boolean isAccessActive() {
        return accessProvisioningStatus == AccessProvisioningStatus.ACTIVE;
    }

    public boolean isAccessFailed() {
        return accessProvisioningStatus == AccessProvisioningStatus.FAILED;
    }

    private void recordCreatedEvent(long eventVersion, Instant occurredAt) {
        String memberIdValue = getId().getValue();
        String merchantIdValue = merchantId.getValue();
        String userIdValue = userId.getValue();
        String invitedByValue = invitedBy == null ? null : invitedBy.getValue();
        MerchantMemberCreatedEvent event = new MerchantMemberCreatedEvent(
                memberIdValue,
                merchantIdValue,
                userIdValue,
                role.name(),
                role.isAdmin(),
                MemberStatus.ACTIVE.name(),
                invitedByValue,
                eventVersion,
                occurredAt
        );
        addEvent(event);
    }

    private void requireNotSoleAdmin(long activeAdminCount) {
        if (activeAdminCount <= 1) {
            String merchantIdValue = merchantId.getValue();
            String memberIdValue = getId().getValue();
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
}
