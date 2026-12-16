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
        this(id, merchantId, userId, role, status, invitedBy, invitationExpiresAt, joinedAt, createdAt, updatedAt, version, AccessProvisioningStatus.ACTIVE, null);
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
        this.accessProvisioningStatus = accessProvisioningStatus != null ? accessProvisioningStatus : AccessProvisioningStatus.ACTIVE;
        this.accessProvisioningError = accessProvisioningError;
    }

    public static MerchantMember createAdmin(Id id, Id merchantId, Id userId, Instant now) {
        MerchantRole adminRole = MerchantRole.merchantAdmin();
        MerchantMember member = new MerchantMember(
                id,
                merchantId,
                userId,
                adminRole,
                MemberStatus.ACTIVE,
                null,
                null,
                now,
                now,
                now,
                0,
                AccessProvisioningStatus.ACTIVE,
                null
        );
        member.addEvent(new MerchantMemberCreatedEvent(
                id.getValue(),
                merchantId.getValue(),
                userId.getValue(),
                adminRole.name(),
                true,
                MemberStatus.ACTIVE.name(),
                null,
                1,
                now
        ));
        return member;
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
        MerchantMember member = new MerchantMember(
                id,
                merchantId,
                userId,
                requiredRole,
                MemberStatus.ACTIVE,
                invitedBy,
                null,
                now,
                now,
                now,
                0,
                AccessProvisioningStatus.ACTIVE,
                null
        );
        String invitedByValue = invitedBy == null ? null : invitedBy.getValue();
        member.addEvent(new MerchantMemberCreatedEvent(
                id.getValue(),
                merchantId.getValue(),
                userId.getValue(),
                requiredRole.name(),
                requiredRole.isAdmin(),
                MemberStatus.ACTIVE.name(),
                invitedByValue,
                1,
                now
        ));
        return member;
    }

    public void reactivateFromInvitation(
            MerchantRole newRole,
            Id newInvitedBy,
            Instant now
    ) {
        if (status != MemberStatus.REMOVED) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvalidMemberStatusTransition(status.name(), MemberStatus.ACTIVE.name()),
                    "Only REMOVED members can be reactivated from an invitation"
            );
        }
        MerchantRole requiredRole = Objects.requireNonNull(newRole, "role is required");
        this.role = requiredRole;
        this.status = MemberStatus.ACTIVE;
        this.invitedBy = newInvitedBy;
        this.invitationExpiresAt = null;
        this.joinedAt = now;
        this.updatedAt = now;
        this.accessProvisioningStatus = AccessProvisioningStatus.ACTIVE;
        this.accessProvisioningError = null;
        String invitedByValue = newInvitedBy == null ? null : newInvitedBy.getValue();
        addEvent(new MerchantMemberCreatedEvent(
                getId().getValue(),
                merchantId.getValue(),
                userId.getValue(),
                requiredRole.name(),
                requiredRole.isAdmin(),
                MemberStatus.ACTIVE.name(),
                invitedByValue,
                version + 1,
                now
        ));
    }

    public static MerchantMember invite(
            Id id,
            Id merchantId,
            Id userId,
            MerchantRole role,
            Id invitedBy,
            Instant expiresAt,
            Instant now
    ) {
        Objects.requireNonNull(role, "role is required");
        if (expiresAt != null && !expiresAt.isAfter(now)) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvalidField("invitationExpiresAt"),
                    "Invitation expiration must be in the future"
            );
        }

        MerchantMember member = new MerchantMember(
                id,
                merchantId,
                userId,
                role,
                MemberStatus.INVITED,
                Objects.requireNonNull(invitedBy, "invitedBy is required"),
                expiresAt,
                null,
                now,
                now,
                0,
                AccessProvisioningStatus.PENDING,
                null
        );
        member.addEvent(new MerchantMemberCreatedEvent(
                id.getValue(),
                merchantId.getValue(),
                userId.getValue(),
                role.name(),
                role.isAdmin(),
                MemberStatus.INVITED.name(),
                invitedBy.getValue(),
                1,
                now
        ));
        return member;
    }

    public void reinvite(
            MerchantRole newRole,
            Id newInvitedBy,
            Instant newExpiresAt,
            Instant now
    ) {
        if (status != MemberStatus.REMOVED) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvalidMemberStatusTransition(status.name(), MemberStatus.INVITED.name()),
                    "Only REMOVED members can be reinvited"
            );
        }
        MerchantRole requiredRole = Objects.requireNonNull(newRole, "role is required");
        Id requiredInviter = Objects.requireNonNull(newInvitedBy, "invitedBy is required");
        if (newExpiresAt != null && !newExpiresAt.isAfter(now)) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvalidField("invitationExpiresAt"),
                    "Invitation expiration must be in the future"
            );
        }

        this.role = requiredRole;
        this.status = MemberStatus.INVITED;
        this.invitedBy = requiredInviter;
        this.invitationExpiresAt = newExpiresAt;
        this.joinedAt = null;
        this.updatedAt = now;
        this.accessProvisioningStatus = AccessProvisioningStatus.PENDING;
        this.accessProvisioningError = null;
        addEvent(new MerchantMemberCreatedEvent(
                getId().getValue(),
                merchantId.getValue(),
                userId.getValue(),
                requiredRole.name(),
                requiredRole.isAdmin(),
                MemberStatus.INVITED.name(),
                requiredInviter.getValue(),
                version + 1,
                now
        ));
    }

    public void accept(Id actorUserId, Instant now) {
        if (status != MemberStatus.INVITED) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvalidMemberStatusTransition(status.name(), MemberStatus.ACTIVE.name()),
                    "Member is not in INVITED state"
            );
        }
        if (!userId.equals(actorUserId)) {
            throw new MerchantDomainException(
                    new MerchantDomainError.ApplicantAccessForbidden(merchantId.getValue()),
                    "Only the invited user can accept this invitation"
            );
        }
        if (isExpired(now)) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvitationExpired(getId().getValue(), String.valueOf(invitationExpiresAt)),
                    "Invitation has expired"
            );
        }

        this.status = MemberStatus.ACTIVE;
        this.joinedAt = now;
        this.updatedAt = now;
        addEvent(new MerchantMemberRoleChangedEvent(
                getId().getValue(),
                merchantId.getValue(),
                userId.getValue(),
                null,
                role.name(),
                version + 1,
                now
        ));
    }

    public void changeRole(MerchantRole newRole, Instant now) {
        Objects.requireNonNull(newRole, "newRole is required");
        if (status != MemberStatus.ACTIVE) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvalidMemberStatusTransition(status.name(), "CHANGE_ROLE"),
                    "Cannot change role of a member that is not ACTIVE"
            );
        }
        if (this.role.equals(newRole)) {
            return;
        }

        MerchantRole previousRole = this.role;
        this.role = newRole;
        this.updatedAt = now;
        addEvent(new MerchantMemberRoleChangedEvent(
                getId().getValue(),
                merchantId.getValue(),
                userId.getValue(),
                previousRole.name(),
                newRole.name(),
                version + 1,
                now
        ));
    }

    public void remove(Instant now) {
        if (status == MemberStatus.REMOVED) {
            return;
        }
        this.status = MemberStatus.REMOVED;
        this.updatedAt = now;
        addEvent(new MerchantMemberRemovedEvent(
                getId().getValue(),
                merchantId.getValue(),
                userId.getValue(),
                role.name(),
                version + 1,
                now
        ));
    }

    public void recordProvisioningSuccess(long expectedVersion, Instant now) {
        if (status == MemberStatus.REMOVED) {
            return;
        }
        if (version != expectedVersion) {
            return;
        }
        this.accessProvisioningStatus = AccessProvisioningStatus.ACTIVE;
        this.accessProvisioningError = null;
        this.updatedAt = now != null ? now : Instant.now();
    }

    public void recordProvisioningFailure(String errorCode, long expectedVersion, Instant now) {
        if (status == MemberStatus.REMOVED) {
            return;
        }
        if (version != expectedVersion) {
            return;
        }
        this.accessProvisioningStatus = AccessProvisioningStatus.FAILED;
        this.accessProvisioningError = errorCode;
        this.updatedAt = now != null ? now : Instant.now();
    }

    public boolean isAdmin() {
        return role != null && role.isAdmin();
    }

    public boolean isExpired(Instant now) {
        return invitationExpiresAt != null && !invitationExpiresAt.isAfter(now);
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
}
