package com.merchant.domain.aggregate;

import com.grab.framework.id.impl.CommonId;
import com.merchant.domain.enums.AccessProvisioningStatus;
import com.merchant.domain.enums.MemberStatus;
import com.merchant.domain.event.MerchantMemberCreatedEvent;
import com.merchant.domain.event.MerchantMemberRemovedEvent;
import com.merchant.domain.event.MerchantMemberRoleChangedEvent;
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

        assertThat(member.getAccessProvisioningStatus()).isEqualTo(com.merchant.domain.enums.AccessProvisioningStatus.ACTIVE);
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
        member.remove(now.plusSeconds(10));
        member.recordProvisioningSuccess(0, now.plusSeconds(30));

        assertThat(member.getStatus()).isEqualTo(MemberStatus.REMOVED);
        assertThat(member.getAccessProvisioningStatus()).isEqualTo(AccessProvisioningStatus.ACTIVE);
    }


    @Test
    void invite_shouldCreateInvitedMemberAndEmitCreatedEvent() {
        Instant expiresAt = now.plusSeconds(86400);
        MerchantRole customRole = MerchantRole.of("OPERATOR");
        MerchantMember member = MerchantMember.invite(
                memberId, merchantId, userId, customRole, adminUserId, expiresAt, now
        );

        assertThat(member.getStatus()).isEqualTo(MemberStatus.INVITED);
        assertThat(member.getRole()).isEqualTo(customRole);
        assertThat(member.isAdmin()).isFalse();
        assertThat(member.getInvitedBy()).isEqualTo(adminUserId);
        assertThat(member.getInvitationExpiresAt()).isEqualTo(expiresAt);
        assertThat(member.getJoinedAt()).isNull();
        assertThat(member.getEvents()).hasSize(1);
        assertThat(member.getEvents().getFirst()).isInstanceOf(MerchantMemberCreatedEvent.class);

        MerchantMemberCreatedEvent event = (MerchantMemberCreatedEvent) member.getEvents().getFirst();
        assertThat(event.role()).isEqualTo("OPERATOR");
        assertThat(event.isAdmin()).isFalse();
        assertThat(event.status()).isEqualTo("INVITED");
        assertThat(event.invitedBy()).isEqualTo(adminUserId.getValue());
    }

    @Test
    void invite_asAdmin_shouldCreateInvitedAdminMember() {
        MerchantMember invitedAdmin = MerchantMember.invite(
                memberId, merchantId, userId, MerchantRole.merchantAdmin(), adminUserId, now.plusSeconds(3600), now
        );

        assertThat(invitedAdmin.getStatus()).isEqualTo(MemberStatus.INVITED);
        assertThat(invitedAdmin.isAdmin()).isTrue();
        MerchantMemberCreatedEvent event = (MerchantMemberCreatedEvent) invitedAdmin.getEvents().getFirst();
        assertThat(event.isAdmin()).isTrue();
        assertThat(event.status()).isEqualTo("INVITED");
    }

    @Test
    void reinvite_whenRemoved_shouldTransitionToInvitedAndResetJoinedAt() {
        MerchantMember member = MerchantMember.invite(
                memberId, merchantId, userId, MerchantRole.of("OPERATOR"), adminUserId, now.plusSeconds(3600), now
        );
        member.accept(userId, now.plusSeconds(60));
        member.remove(now.plusSeconds(120));

        Instant reinvitedAt = now.plusSeconds(240);
        Instant newExpiry = reinvitedAt.plusSeconds(7200);
        MerchantRole newRole = MerchantRole.merchantAdmin();
        member.reinvite(newRole, adminUserId, newExpiry, reinvitedAt);

        assertThat(member.getStatus()).isEqualTo(MemberStatus.INVITED);
        assertThat(member.getRole()).isEqualTo(newRole);
        assertThat(member.getJoinedAt()).isNull();
        assertThat(member.getInvitationExpiresAt()).isEqualTo(newExpiry);
        assertThat(member.getEvents().getLast()).isInstanceOf(MerchantMemberCreatedEvent.class);
    }

    @Test
    void reinvite_whenActive_shouldThrowException() {
        MerchantMember member = MerchantMember.createAdmin(memberId, merchantId, userId, now);

        assertThatThrownBy(() -> member.reinvite(MerchantRole.of("OPERATOR"), adminUserId, now.plusSeconds(3600), now))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void invite_withPastExpiration_shouldThrowException() {
        MerchantRole customRole = MerchantRole.of("OPERATOR");
        assertThatThrownBy(() -> MerchantMember.invite(
                memberId, merchantId, userId, customRole, adminUserId, now.minusSeconds(10), now
        )).isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void accept_byInvitedUser_shouldBecomeActive() {
        Instant expiresAt = now.plusSeconds(86400);
        MerchantRole customRole = MerchantRole.of("OPERATOR");
        MerchantMember member = MerchantMember.invite(
                memberId, merchantId, userId, customRole, adminUserId, expiresAt, now
        );

        Instant acceptedAt = now.plusSeconds(300);
        member.accept(userId, acceptedAt);

        assertThat(member.getStatus()).isEqualTo(MemberStatus.ACTIVE);
        assertThat(member.getJoinedAt()).isEqualTo(acceptedAt);
        assertThat(member.getEvents()).hasSize(2);
        assertThat(member.getEvents().getLast()).isInstanceOf(MerchantMemberRoleChangedEvent.class);

        MerchantMemberRoleChangedEvent roleEvent = (MerchantMemberRoleChangedEvent) member.getEvents().getLast();
        assertThat(roleEvent.previousRole()).isNull();
        assertThat(roleEvent.newRole()).isEqualTo("OPERATOR");
    }

    @Test
    void accept_byDifferentUser_shouldThrowException() {
        Instant expiresAt = now.plusSeconds(86400);
        MerchantRole customRole = MerchantRole.of("OPERATOR");
        MerchantMember member = MerchantMember.invite(
                memberId, merchantId, userId, customRole, adminUserId, expiresAt, now
        );

        CommonId wrongUser = new CommonId("usr-wrong");
        assertThatThrownBy(() -> member.accept(wrongUser, now.plusSeconds(10)))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void accept_whenExpired_shouldThrowException() {
        Instant expiresAt = now.plusSeconds(3600);
        MerchantRole customRole = MerchantRole.of("OPERATOR");
        MerchantMember member = MerchantMember.invite(
                memberId, merchantId, userId, customRole, adminUserId, expiresAt, now
        );

        Instant afterExpiry = expiresAt.plusSeconds(10);
        assertThatThrownBy(() -> member.accept(userId, afterExpiry))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void changeRole_whenActive_shouldUpdateRoleAndEmitEvent() {
        MerchantMember member = MerchantMember.createAdmin(memberId, merchantId, userId, now);

        Instant changedAt = now.plusSeconds(60);
        MerchantRole newRole = MerchantRole.of("ANALYST");
        member.changeRole(newRole, changedAt);

        assertThat(member.getRole()).isEqualTo(newRole);
        assertThat(member.getEvents().getLast()).isInstanceOf(MerchantMemberRoleChangedEvent.class);

        MerchantMemberRoleChangedEvent event = (MerchantMemberRoleChangedEvent) member.getEvents().getLast();
        assertThat(event.previousRole()).isEqualTo("MERCHANT_ADMIN");
        assertThat(event.newRole()).isEqualTo("ANALYST");
    }

    @Test
    void changeRole_whenInvited_shouldThrowException() {
        MerchantRole customRole = MerchantRole.of("OPERATOR");
        MerchantMember member = MerchantMember.invite(
                memberId, merchantId, userId, customRole, adminUserId, now.plusSeconds(3600), now
        );

        MerchantRole newRole = MerchantRole.of("ANALYST");
        assertThatThrownBy(() -> member.changeRole(newRole, now.plusSeconds(10)))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void remove_shouldSetRemovedAndEmitEvent() {
        MerchantMember member = MerchantMember.createAdmin(memberId, merchantId, userId, now);

        Instant removedAt = now.plusSeconds(120);
        member.remove(removedAt);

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
    void reactivateFromInvitation_whenRemoved_shouldRestoreActiveMember() {
        MerchantMember member = MerchantMember.activateFromInvitation(
                memberId, merchantId, userId, MerchantRole.of("OPERATOR"), adminUserId, now
        );
        member.remove(now.plusSeconds(60));

        Instant rejoinedAt = now.plusSeconds(120);
        MerchantRole newRole = MerchantRole.of("SUPERVISOR");
        member.reactivateFromInvitation(newRole, adminUserId, rejoinedAt);

        assertThat(member.getStatus()).isEqualTo(MemberStatus.ACTIVE);
        assertThat(member.getRole()).isEqualTo(newRole);
        assertThat(member.getJoinedAt()).isEqualTo(rejoinedAt);
        assertThat(member.isAccessActive()).isTrue();
        assertThat(member.getEvents().getLast()).isInstanceOf(MerchantMemberCreatedEvent.class);
    }
}
