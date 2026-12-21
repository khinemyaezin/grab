package com.merchant.application.service;

import com.grab.framework.id.impl.CommonId;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.model.write.RemoveMerchantMemberCommand;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.MerchantMember;
import com.merchant.domain.enums.AccessProvisioningStatus;
import com.merchant.domain.enums.MemberStatus;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.MerchantMemberRepository;
import com.merchant.domain.service.MerchantTeamGovernanceService;
import com.merchant.domain.valueobject.BusinessRegistration;
import com.merchant.domain.valueobject.ContactInformation;
import com.merchant.domain.valueobject.MerchantName;
import com.merchant.domain.valueobject.MerchantRole;
import com.merchant.domain.valueobject.RegisteredAddress;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RemoveMerchantMemberServiceTest {

    private final Instant now = Instant.parse("2026-09-23T10:00:00Z");
    private final CommonId merchantId = new CommonId("mer-1");
    private final CommonId applicantId = new CommonId("usr-applicant");
    private final CommonId targetMemberId = new CommonId("mem-target");
    private final CommonId targetUserId = new CommonId("usr-target");

    private MerchantAccountRepository merchants;
    private MerchantMemberRepository members;
    private RemoveMerchantMemberService service;

    @BeforeEach
    void setUp() {
        merchants = Mockito.mock(MerchantAccountRepository.class);
        members = Mockito.mock(MerchantMemberRepository.class);
        IdentityAccessInvitationPort invitationPort = Mockito.mock(IdentityAccessInvitationPort.class);
        service = new RemoveMerchantMemberService(
                merchants, members, new MerchantTeamGovernanceService(), invitationPort
        );

        MerchantAccount merchant = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.THIRD_PARTY, "SG", "Test Store", now
        );
        merchant.updateProfile(
                new MerchantName("Legal Name", "Test Store"),
                new BusinessRegistration("SG", "REG-001"),
                new ContactInformation("owner@test.com", "+6590001111"),
                new RegisteredAddress("1 Main Rd", null, "Singapore", "SG", "018989", "SG"),
                now
        );
        merchant.submit(applicantId, now);
        merchant.approve(new CommonId("reviewer"), now);
        when(merchants.findByIdForUpdate(merchantId)).thenReturn(Optional.of(merchant));
        when(members.save(any(MerchantMember.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void remove_soleActiveAdmin_shouldFail() {
        MerchantMember soleAdmin = new MerchantMember(
                targetMemberId, merchantId, targetUserId,
                MerchantRole.of("MERCHANT_ADMIN"), MemberStatus.ACTIVE, applicantId, null, now, now, now, 0,
                AccessProvisioningStatus.ACTIVE, null
        );
        when(members.findById(targetMemberId)).thenReturn(Optional.of(soleAdmin));
        when(members.countActiveAdmins(merchantId)).thenReturn(1L);

        RemoveMerchantMemberCommand command = new RemoveMerchantMemberCommand(
                merchantId, targetMemberId, applicantId, Set.of()
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.CannotDemoteSoleAdmin.class));
        verify(merchants).findByIdForUpdate(merchantId);
    }

    @Test
    void remove_invitedAdmin_shouldSucceedWithoutSoleAdminError() {
        MerchantMember invitedAdmin = new MerchantMember(
                targetMemberId, merchantId, targetUserId,
                MerchantRole.of("MERCHANT_ADMIN"), MemberStatus.INVITED, applicantId, now.plusSeconds(3600), null, now, now, 0,
                AccessProvisioningStatus.ACTIVE, null
        );
        when(members.findById(targetMemberId)).thenReturn(Optional.of(invitedAdmin));
        when(members.countActiveAdmins(merchantId)).thenReturn(1L);

        MerchantMemberResult result = service.execute(new RemoveMerchantMemberCommand(
                merchantId, targetMemberId, applicantId, Set.of()
        ));

        assertThat(result.status()).isEqualTo("REMOVED");
    }

    @Test
    void remove_secondActiveAdmin_whenTwoExist_shouldSucceed() {
        MerchantMember secondAdmin = new MerchantMember(
                targetMemberId, merchantId, targetUserId,
                MerchantRole.of("MERCHANT_ADMIN"), MemberStatus.ACTIVE, applicantId, null, now, now, now, 0,
                AccessProvisioningStatus.ACTIVE, null
        );
        when(members.findById(targetMemberId)).thenReturn(Optional.of(secondAdmin));
        when(members.countActiveAdmins(merchantId)).thenReturn(2L);

        MerchantMemberResult result = service.execute(new RemoveMerchantMemberCommand(
                merchantId, targetMemberId, applicantId, Set.of()
        ));

        assertThat(result.status()).isEqualTo("REMOVED");
    }
}
