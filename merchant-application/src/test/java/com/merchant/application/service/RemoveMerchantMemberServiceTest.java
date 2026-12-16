package com.merchant.application.service;

import com.grab.framework.id.impl.CommonId;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.MerchantMember;
import com.merchant.domain.enums.MemberStatus;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.policy.MerchantOwnershipPolicy;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.MerchantMemberRepository;
import com.merchant.domain.valueobject.MerchantRole;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.model.write.RemoveMerchantMemberCommand;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class RemoveMerchantMemberServiceTest {

    private final Instant now = Instant.parse("2026-09-23T10:00:00Z");
    private final CommonId merchantId = new CommonId("mer-1");
    private final CommonId applicantId = new CommonId("usr-applicant");
    private final CommonId targetMemberId = new CommonId("mem-target");
    private final CommonId targetUserId = new CommonId("usr-target");

    private MerchantAccountRepository merchants;
    private MerchantMemberRepository members;
    private IdentityAccessInvitationPort invitationPort;
    private RemoveMerchantMemberService service;

    @BeforeEach
    void setUp() {
        merchants = Mockito.mock(MerchantAccountRepository.class);
        members = Mockito.mock(MerchantMemberRepository.class);
        invitationPort = Mockito.mock(IdentityAccessInvitationPort.class);
        MerchantOwnershipPolicy ownershipPolicy = new MerchantOwnershipPolicy();
        service = new RemoveMerchantMemberService(merchants, members, ownershipPolicy, invitationPort);

        MerchantAccount merchant = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.THIRD_PARTY, "SG", "Test Store", now
        );
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(members.save(any(MerchantMember.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void remove_soleActiveAdmin_shouldFail() {
        MerchantMember soleAdmin = new MerchantMember(
                targetMemberId, merchantId, targetUserId,
                MerchantRole.of("MERCHANT_ADMIN"), MemberStatus.ACTIVE, applicantId, null, now, now, now, 0
        );
        when(members.findById(targetMemberId)).thenReturn(Optional.of(soleAdmin));
        when(members.countActiveAdmins(merchantId)).thenReturn(1L);

        RemoveMerchantMemberCommand command = new RemoveMerchantMemberCommand(
                merchantId, targetMemberId, applicantId, Set.of()
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void remove_invitedAdmin_shouldSucceedWithoutSoleAdminError() {
        MerchantMember invitedAdmin = new MerchantMember(
                targetMemberId, merchantId, targetUserId,
                MerchantRole.of("MERCHANT_ADMIN"), MemberStatus.INVITED, applicantId, now.plusSeconds(3600), null, now, now, 0
        );
        when(members.findById(targetMemberId)).thenReturn(Optional.of(invitedAdmin));
        when(members.countActiveAdmins(merchantId)).thenReturn(1L);

        RemoveMerchantMemberCommand command = new RemoveMerchantMemberCommand(
                merchantId, targetMemberId, applicantId, Set.of()
        );
        MerchantMemberResult result = service.execute(command);

        assertThat(result.status()).isEqualTo("REMOVED");
    }

    @Test
    void remove_secondActiveAdmin_whenTwoExist_shouldSucceed() {
        MerchantMember secondAdmin = new MerchantMember(
                targetMemberId, merchantId, targetUserId,
                MerchantRole.of("MERCHANT_ADMIN"), MemberStatus.ACTIVE, applicantId, null, now, now, now, 0
        );
        when(members.findById(targetMemberId)).thenReturn(Optional.of(secondAdmin));
        when(members.countActiveAdmins(merchantId)).thenReturn(2L);

        RemoveMerchantMemberCommand command = new RemoveMerchantMemberCommand(
                merchantId, targetMemberId, applicantId, Set.of()
        );
        MerchantMemberResult result = service.execute(command);

        assertThat(result.status()).isEqualTo("REMOVED");
    }
}
