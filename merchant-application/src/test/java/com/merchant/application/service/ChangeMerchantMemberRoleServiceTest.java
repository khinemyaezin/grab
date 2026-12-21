package com.merchant.application.service;

import com.grab.framework.id.impl.CommonId;
import com.merchant.application.model.write.ChangeMerchantMemberRoleCommand;
import com.merchant.application.model.write.MerchantMemberResult;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChangeMerchantMemberRoleServiceTest {
    private final Instant now = Instant.parse("2026-09-23T10:00:00Z");
    private final CommonId merchantId = new CommonId("mer-1");
    private final CommonId applicantId = new CommonId("usr-applicant");
    private final CommonId targetMemberId = new CommonId("mem-target");
    private final CommonId targetUserId = new CommonId("usr-target");
    private final CommonId staffUserId = new CommonId("usr-staff");

    private MerchantAccountRepository merchants;
    private MerchantMemberRepository members;
    private ChangeMerchantMemberRoleService service;

    @BeforeEach
    void setUp() {
        merchants = Mockito.mock(MerchantAccountRepository.class);
        members = Mockito.mock(MerchantMemberRepository.class);
        service = new ChangeMerchantMemberRoleService(
                merchants, members, new MerchantTeamGovernanceService(), null, null
        );
        when(members.save(any(MerchantMember.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void changeRole_byApplicant_acquiresLockAndSucceeds() {
        when(merchants.findByIdForUpdate(merchantId)).thenReturn(Optional.of(activeBusinessMerchant()));

        MerchantMember target = new MerchantMember(
                targetMemberId, merchantId, targetUserId,
                MerchantRole.of("OPERATOR"), MemberStatus.ACTIVE, applicantId, null, now, now, now, 0,
                AccessProvisioningStatus.ACTIVE, null
        );
        when(members.findById(targetMemberId)).thenReturn(Optional.of(target));

        MerchantMemberResult result = service.execute(new ChangeMerchantMemberRoleCommand(
                merchantId, targetMemberId, applicantId, MerchantRole.of("SUPERVISOR")
        ));
        assertThat(result.role()).isEqualTo("SUPERVISOR");
        verify(merchants).findByIdForUpdate(merchantId);
    }

    @Test
    void changeRole_byStaff_shouldFailUnauthorized() {
        when(merchants.findByIdForUpdate(merchantId)).thenReturn(Optional.of(activeBusinessMerchant()));

        MerchantMember target = new MerchantMember(
                targetMemberId, merchantId, targetUserId,
                MerchantRole.of("OPERATOR"), MemberStatus.ACTIVE, applicantId, null, now, now, now, 0,
                AccessProvisioningStatus.ACTIVE, null
        );
        when(members.findById(targetMemberId)).thenReturn(Optional.of(target));
        MerchantMember staffMember = new MerchantMember(
                new CommonId("mem-staff"), merchantId, staffUserId,
                MerchantRole.of("OPERATOR"), MemberStatus.ACTIVE, applicantId, null, now, now, now, 0,
                AccessProvisioningStatus.ACTIVE, null
        );
        when(members.findByMerchantIdAndUserId(merchantId, staffUserId)).thenReturn(Optional.of(staffMember));

        assertThatThrownBy(() -> service.execute(new ChangeMerchantMemberRoleCommand(
                merchantId, targetMemberId, staffUserId, MerchantRole.of("SUPERVISOR")
        )))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.UnauthorizedMemberOperation.class));
    }

    @Test
    void changeRole_byAnotherAdminOnPrimaryOwner_shouldFailCannotModifyPrimaryOwner() {
        when(merchants.findByIdForUpdate(merchantId)).thenReturn(Optional.of(activeBusinessMerchant()));

        CommonId otherAdminUserId = new CommonId("usr-other-admin");
        MerchantMember otherAdmin = MerchantMember.createAdmin(
                new CommonId("mem-other-admin"), merchantId, otherAdminUserId, now
        );
        MerchantMember primaryOwner = MerchantMember.createAdmin(
                targetMemberId, merchantId, applicantId, now
        );
        when(members.findById(targetMemberId)).thenReturn(Optional.of(primaryOwner));
        when(members.findByMerchantIdAndUserId(merchantId, otherAdminUserId)).thenReturn(Optional.of(otherAdmin));

        assertThatThrownBy(() -> service.execute(new ChangeMerchantMemberRoleCommand(
                merchantId, targetMemberId, otherAdminUserId, MerchantRole.of("SUPERVISOR")
        )))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.CannotModifyPrimaryOwner.class));
    }

    @Test
    void changeRole_whenDemotingSoleAdmin_shouldThrowDomainException() {
        when(merchants.findByIdForUpdate(merchantId)).thenReturn(Optional.of(activeBusinessMerchant()));

        MerchantMember soleAdmin = MerchantMember.createAdmin(targetMemberId, merchantId, targetUserId, now);
        when(members.findById(targetMemberId)).thenReturn(Optional.of(soleAdmin));
        when(members.countActiveAdmins(merchantId)).thenReturn(1L);

        assertThatThrownBy(() -> service.execute(new ChangeMerchantMemberRoleCommand(
                merchantId, targetMemberId, applicantId, MerchantRole.of("SUPERVISOR")
        )))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.CannotDemoteSoleAdmin.class));
    }

    @Test
    void changeRole_whenMerchantNotOperational_shouldFailMerchantNotOperational() {
        MerchantAccount draftMerchant = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.THIRD_PARTY, "US", "Test Merchant", now
        );
        when(merchants.findByIdForUpdate(merchantId)).thenReturn(Optional.of(draftMerchant));

        assertThatThrownBy(() -> service.execute(new ChangeMerchantMemberRoleCommand(
                merchantId, targetMemberId, applicantId, MerchantRole.of("SUPERVISOR")
        )))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.MerchantNotOperational.class));
    }

    @Test
    void changeRole_onC2CSeller_shouldFailTeamManagementNotSupported() {
        MerchantAccount c2cMerchant = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.C2C_SELLER, "SG", "Alex Closet", now
        );
        c2cMerchant.updateProfile(
                new MerchantName("Alex Tan", "Alex Closet"),
                null,
                new ContactInformation("alex@test.com", "+6591112222"),
                new RegisteredAddress("12 Orchard Rd", null, "Singapore", null, "238858", "SG"),
                now
        );
        c2cMerchant.submit(applicantId, now);
        c2cMerchant.approve(new CommonId("system"), now);
        when(merchants.findByIdForUpdate(merchantId)).thenReturn(Optional.of(c2cMerchant));

        assertThatThrownBy(() -> service.execute(new ChangeMerchantMemberRoleCommand(
                merchantId, targetMemberId, applicantId, MerchantRole.of("SUPERVISOR")
        )))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.TeamManagementNotSupported.class));
    }

    private MerchantAccount activeBusinessMerchant() {
        MerchantAccount merchant = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.THIRD_PARTY, "US", "Test Merchant", now
        );
        merchant.updateProfile(
                new MerchantName("Legal Name", "Test Merchant"),
                new BusinessRegistration("US", "REG-001"),
                new ContactInformation("owner@test.com", "+15550001"),
                new RegisteredAddress("1 Main Rd", null, "NY", "NY", "10001", "US"),
                now
        );
        merchant.submit(applicantId, now);
        merchant.approve(new CommonId("reviewer"), now);
        return merchant;
    }
}
