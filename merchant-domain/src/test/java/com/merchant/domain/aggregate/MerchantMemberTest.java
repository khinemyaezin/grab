package com.merchant.domain.aggregate;

import com.grab.framework.id.impl.CommonId;
import com.merchant.domain.enums.AccessProvisioningStatus;
import com.merchant.domain.enums.MemberStatus;
import com.merchant.domain.event.MerchantMemberCreatedEvent;
import com.merchant.domain.event.MerchantMemberRemovedEvent;
import com.merchant.domain.event.MerchantMemberRoleChangedEvent;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.valueobject.MerchantRole;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MerchantMemberTest {
    private final Instant now = Instant.parse("2026-09-23T10:00:00Z");
    private final CommonId memberId = new CommonId("mem-1");
    private final CommonId merchantId = new CommonId("mer-1");
    private final CommonId otherMerchantId = new CommonId("mer-other");
    private final CommonId userId = new CommonId("usr-1");
    private final CommonId adminUserId = new CommonId("usr-admin");

    @Test
    void createAdmin_shouldCreateActiveAdminAndEmitCreatedEvent() {
        MerchantMember member = MerchantMember.createAdmin(memberId, merchantId, userId, now);

        assertThat(member.getId()).isEqualTo(memberId);
        assertThat(member.getMerchantId()).isEqualTo(merchantId);
        assertThat(member.getUserId()).isEqualTo(userId);
        assertThat(member.getRole()).isEqualTo(MerchantRole.merchantAdmin());
        assertThat(member.isAdmin()).isTrue();
        assertThat(member.getStatus()).isEqualTo(MemberStatus.ACTIVE);
        assertThat(member.getJoinedAt()).isEqualTo(now);
        assertThat(member.getEvents()).hasSize(1);
        assertThat(member.getEvents().getFirst()).isInstanceOf(MerchantMemberCreatedEvent.class);

        MerchantMemberCreatedEvent event = (MerchantMemberCreatedEvent) member.getEvents().getFirst();
        assertThat(event.role()).isEqualTo("MERCHANT_ADMIN");
        assertThat(event.isAdmin()).isTrue();
        assertThat(event.status()).isEqualTo("ACTIVE");
        assertThat(event.invitedBy()).isNull();
        assertThat(member.getAccessProvisioningStatus()).isEqualTo(AccessProvisioningStatus.ACTIVE);
        assertThat(member.isAccessActive()).isTrue();
    }

    @Test
    void recordProvisioningSuccess_shouldUpdateStatusToActive() {
        MerchantMember member = MerchantMember.createAdmin(memberId, merchantId, userId, now);
        member.recordProvisioningSuccess(0, now.plusSeconds(30));

        assertThat(member.getAccessProvisioningStatus()).isEqualTo(AccessProvisioningStatus.ACTIVE);
        assertThat(member.isAccessActive()).isTrue();
        assertThat(member.getAccessProvisioningError()).isNull();
    }

    @Test
    void recordProvisioningFailure_shouldUpdateStatusToFailedAndSaveError() {
        MerchantMember member = MerchantMember.createAdmin(memberId, merchantId, userId, now);
        member.recordProvisioningFailure("CATALOG_DEPENDENCY_MISSING", 0, now.plusSeconds(30));

        assertThat(member.getAccessProvisioningStatus()).isEqualTo(AccessProvisioningStatus.FAILED);
        assertThat(member.isAccessFailed()).isTrue();
        assertThat(member.getAccessProvisioningError()).isEqualTo("CATALOG_DEPENDENCY_MISSING");
    }

    @Test
    void recordProvisioningSuccess_whenRemoved_shouldIgnore() {
        MerchantMember member = MerchantMember.createAdmin(memberId, merchantId, userId, now);
        member.remove(2L, now.plusSeconds(10));
        member.recordProvisioningSuccess(0, now.plusSeconds(30));

        assertThat(member.getStatus()).isEqualTo(MemberStatus.REMOVED);
        assertThat(member.getAccessProvisioningStatus()).isEqualTo(AccessProvisioningStatus.ACTIVE);
    }

    @Test
    void requireBelongsTo_andRequireNotActive_shouldEnforceInvariants() {
        MerchantMember member = MerchantMember.createAdmin(memberId, merchantId, userId, now);

        member.requireBelongsTo(merchantId);
        assertThatThrownBy(() -> member.requireBelongsTo(otherMerchantId))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.ApplicantAccessForbidden.class));

        assertThatThrownBy(member::requireNotActive)
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.DuplicateMerchantMember.class));
    }

    @Test
    void changeRole_whenActiveAndNotSoleAdmin_shouldUpdateRoleAndEmitEvent() {
        MerchantMember member = MerchantMember.createAdmin(memberId, merchantId, userId, now);

        Instant changedAt = now.plusSeconds(60);
        MerchantRole newRole = MerchantRole.of("ANALYST");
        member.changeRole(newRole, 2L, changedAt);

        assertThat(member.getRole()).isEqualTo(newRole);
        assertThat(member.getEvents().getLast()).isInstanceOf(MerchantMemberRoleChangedEvent.class);

        MerchantMemberRoleChangedEvent event = (MerchantMemberRoleChangedEvent) member.getEvents().getLast();
        assertThat(event.previousRole()).isEqualTo("MERCHANT_ADMIN");
        assertThat(event.newRole()).isEqualTo("ANALYST");
    }

    @Test
    void changeRole_whenSoleAdminDemoted_shouldThrowCannotDemoteSoleAdmin() {
        MerchantMember member = MerchantMember.createAdmin(memberId, merchantId, userId, now);

        assertThatThrownBy(() -> member.changeRole(MerchantRole.of("ANALYST"), 1L, now.plusSeconds(60)))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.CannotDemoteSoleAdmin.class));
    }

    @Test
    void changeRole_whenInvited_shouldThrowException() {
        MerchantMember member = new MerchantMember(
                memberId, merchantId, userId, MerchantRole.of("OPERATOR"),
                MemberStatus.INVITED, adminUserId, now.plusSeconds(3600), null, now, now, 0,
                AccessProvisioningStatus.ACTIVE, null
        );

        assertThatThrownBy(() -> member.changeRole(MerchantRole.of("ANALYST"), 2L, now.plusSeconds(10)))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void remove_whenSoleActiveAdmin_shouldThrowCannotDemoteSoleAdmin() {
        MerchantMember member = MerchantMember.createAdmin(memberId, merchantId, userId, now);

        assertThatThrownBy(() -> member.remove(1L, now.plusSeconds(120)))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.CannotDemoteSoleAdmin.class));
    }

    @Test
    void remove_whenInvitedAdmin_shouldSucceedEvenIfActiveAdminCountIsOne() {
        MerchantMember invitedAdmin = new MerchantMember(
                memberId, merchantId, userId, MerchantRole.merchantAdmin(),
                MemberStatus.INVITED, adminUserId, now.plusSeconds(3600), null, now, now, 0,
                AccessProvisioningStatus.ACTIVE, null
        );

        invitedAdmin.remove(1L, now.plusSeconds(120));

        assertThat(invitedAdmin.getStatus()).isEqualTo(MemberStatus.REMOVED);
    }

    @Test
    void remove_whenNotSoleAdmin_shouldSetRemovedAndEmitEvent() {
        MerchantMember member = MerchantMember.createAdmin(memberId, merchantId, userId, now);

        Instant removedAt = now.plusSeconds(120);
        member.remove(2L, removedAt);

        assertThat(member.getStatus()).isEqualTo(MemberStatus.REMOVED);
        assertThat(member.getEvents().getLast()).isInstanceOf(MerchantMemberRemovedEvent.class);

        MerchantMemberRemovedEvent event = (MerchantMemberRemovedEvent) member.getEvents().getLast();
        assertThat(event.role()).isEqualTo("MERCHANT_ADMIN");
    }

    @Test
    void activateFromInvitation_shouldCreateActiveMemberWithoutRoleChangedEvent() {
        MerchantRole role = MerchantRole.of("OPERATOR");
        MerchantMember member = MerchantMember.activateFromInvitation(
                memberId, merchantId, userId, role, adminUserId, now
        );

        assertThat(member.getStatus()).isEqualTo(MemberStatus.ACTIVE);
        assertThat(member.getRole()).isEqualTo(role);
        assertThat(member.getInvitedBy()).isEqualTo(adminUserId);
        assertThat(member.getJoinedAt()).isEqualTo(now);
        assertThat(member.isAccessActive()).isTrue();
        assertThat(member.getEvents()).hasSize(1);
        assertThat(member.getEvents().getFirst()).isInstanceOf(MerchantMemberCreatedEvent.class);
    }

    @Test
    void activateFromInvitation_whenLegacyInvitedOrRemoved_shouldEmitCreatedEventNotRoleChangedEvent() {
        MerchantMember legacyInvited = new MerchantMember(
                memberId, merchantId, userId, MerchantRole.of("OPERATOR"),
                MemberStatus.INVITED, adminUserId, now.plusSeconds(3600), null, now, now, 0,
                AccessProvisioningStatus.ACTIVE, null
        );
        legacyInvited.activateFromInvitation(MerchantRole.of("SUPERVISOR"), adminUserId, now.plusSeconds(60));
        assertThat(legacyInvited.getStatus()).isEqualTo(MemberStatus.ACTIVE);
        assertThat(legacyInvited.getRole()).isEqualTo(MerchantRole.of("SUPERVISOR"));
        assertThat(legacyInvited.getEvents()).hasSize(1);
        assertThat(legacyInvited.getEvents().getFirst()).isInstanceOf(MerchantMemberCreatedEvent.class);

        legacyInvited.remove(2L, now.plusSeconds(120));
        legacyInvited.pullEvents();
        legacyInvited.activateFromInvitation(MerchantRole.of("ANALYST"), adminUserId, now.plusSeconds(180));
        assertThat(legacyInvited.getStatus()).isEqualTo(MemberStatus.ACTIVE);
        assertThat(legacyInvited.getRole()).isEqualTo(MerchantRole.of("ANALYST"));
        assertThat(legacyInvited.getEvents()).hasSize(1);
        assertThat(legacyInvited.getEvents().getFirst()).isInstanceOf(MerchantMemberCreatedEvent.class);
    }

    @Test
    void canManage_andIsUser_shouldReflectActiveAdminPrivilegesAndIdentity() {
        MerchantMember activeAdmin = MerchantMember.createAdmin(memberId, merchantId, userId, now);
        MerchantMember activeStaff = MerchantMember.activateFromInvitation(
                new CommonId("mem-2"), merchantId, adminUserId, MerchantRole.of("OPERATOR"), userId, now
        );

        assertThat(activeAdmin.isUser(userId)).isTrue();
        assertThat(activeAdmin.isUser(adminUserId)).isFalse();
        assertThat(activeAdmin.canManage(MerchantRole.of("OPERATOR"))).isTrue();
        assertThat(activeStaff.canManage(MerchantRole.of("OPERATOR"))).isFalse();

        activeAdmin.remove(2L, now.plusSeconds(30));
        assertThat(activeAdmin.canManage(MerchantRole.of("OPERATOR"))).isFalse();
    }
}
