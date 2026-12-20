package com.merchant.application.service;

import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.merchant.application.model.write.ActivateMerchantMemberFromInvitationCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.domain.aggregate.MerchantMember;
import com.merchant.domain.enums.MemberStatus;
import com.merchant.domain.port.outbound.MerchantMemberRepository;
import com.merchant.domain.valueobject.MerchantRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ActivateMerchantMemberFromInvitationServiceTest {
    private final Instant now = Instant.parse("2026-12-16T00:00:00Z");
    private final CommonId merchantId = new CommonId("mer-1");
    private final CommonId userId = new CommonId("usr-staff");
    private final CommonId inviterId = new CommonId("usr-owner");

    private MerchantMemberRepository members;
    private IdGenerator ids;
    private ActivateMerchantMemberFromInvitationService service;

    @BeforeEach
    void setUp() {
        members = Mockito.mock(MerchantMemberRepository.class);
        ids = Mockito.mock(IdGenerator.class);
        service = new ActivateMerchantMemberFromInvitationService(members, ids);
        when(ids.generateId()).thenReturn(new CommonId("mem-generated"));
        when(members.save(any(MerchantMember.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void execute_whenNoExistingMember_createsActiveMember() {
        when(members.findByMerchantIdAndUserId(merchantId, userId)).thenReturn(Optional.empty());

        ActivateMerchantMemberFromInvitationCommand command = new ActivateMerchantMemberFromInvitationCommand(
                merchantId, userId, "OPERATOR", inviterId, now
        );

        MerchantMemberResult result = service.execute(command);

        assertThat(result.memberId()).isEqualTo("mem-generated");
        assertThat(result.status()).isEqualTo(MemberStatus.ACTIVE.name());
        assertThat(result.role()).isEqualTo("OPERATOR");
        verify(members).save(any(MerchantMember.class));
    }

    @Test
    void execute_whenAlreadyActive_isIdempotent() {
        MerchantMember existing = MerchantMember.activateFromInvitation(
                new CommonId("mem-existing"), merchantId, userId, MerchantRole.of("OPERATOR"), inviterId, now
        );
        when(members.findByMerchantIdAndUserId(merchantId, userId)).thenReturn(Optional.of(existing));

        ActivateMerchantMemberFromInvitationCommand command = new ActivateMerchantMemberFromInvitationCommand(
                merchantId, userId, "OPERATOR", inviterId, now.plusSeconds(30)
        );

        MerchantMemberResult result = service.execute(command);

        assertThat(result.memberId()).isEqualTo("mem-existing");
        assertThat(result.status()).isEqualTo(MemberStatus.ACTIVE.name());
        verify(members, never()).save(any());
    }

    @Test
    void execute_whenPreviouslyRemoved_reactivatesWithNewRole() {
        MerchantMember removed = MerchantMember.activateFromInvitation(
                new CommonId("mem-old"), merchantId, userId, MerchantRole.of("OPERATOR"), inviterId, now
        );
        removed.remove(2L, now.plusSeconds(60));
        when(members.findByMerchantIdAndUserId(merchantId, userId)).thenReturn(Optional.of(removed));

        ActivateMerchantMemberFromInvitationCommand command = new ActivateMerchantMemberFromInvitationCommand(
                merchantId, userId, "SUPERVISOR", inviterId, now.plusSeconds(120)
        );

        MerchantMemberResult result = service.execute(command);

        assertThat(result.memberId()).isEqualTo("mem-old");
        assertThat(result.status()).isEqualTo(MemberStatus.ACTIVE.name());
        assertThat(result.role()).isEqualTo("SUPERVISOR");
        verify(members).save(removed);
    }
}
