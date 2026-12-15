package com.merchant.application.service;

import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.InviteMerchantMemberCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.port.outbound.MerchantRoleDirectoryPort;
import com.merchant.application.port.outbound.MerchantRoleDirectoryPort.RoleDirectoryEntry;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort.UserDirectoryEntry;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.MerchantMember;
import com.merchant.domain.enums.MemberStatus;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.MerchantMemberRepository;
import com.merchant.domain.valueobject.*;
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

class InviteMerchantMemberServiceTest {
    private final Instant now = Instant.now();
    private final CommonId merchantId = new CommonId("mer-1");
    private final CommonId applicantId = new CommonId("usr-applicant");
    private final CommonId adminMemberUserId = new CommonId("usr-admin-member");
    private final CommonId nonAdminUserId = new CommonId("usr-non-admin");
    private final CommonId targetUserId = new CommonId("usr-target");

    private MerchantAccountRepository merchants;
    private MerchantMemberRepository members;
    private IdGenerator ids;
    private MerchantUserDirectoryPort userDirectory;
    private MerchantRoleDirectoryPort roleDirectory;
    private InviteMerchantMemberService service;

    @BeforeEach
    void setUp() {
        merchants = Mockito.mock(MerchantAccountRepository.class);
        members = Mockito.mock(MerchantMemberRepository.class);
        ids = Mockito.mock(IdGenerator.class);
        userDirectory = Mockito.mock(MerchantUserDirectoryPort.class);
        roleDirectory = Mockito.mock(MerchantRoleDirectoryPort.class);
        service = new InviteMerchantMemberService(merchants, members, ids, userDirectory, roleDirectory);

        when(ids.generateId()).thenReturn(new CommonId("new-member-id"));
        when(ids.convertIdFrom(targetUserId.getValue())).thenReturn(targetUserId);
        when(roleDirectory.findAssignableRole("OPERATOR"))
                .thenReturn(Optional.of(new RoleDirectoryEntry("OPERATOR", Set.of("CATALOG_READ"))));
        when(members.save(any(MerchantMember.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void invite_byApplicant_shouldSucceed() {
        MerchantAccount merchant = activeMerchant();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(members.existsByMerchantIdAndUserId(merchantId, targetUserId)).thenReturn(false);

        MerchantRole operatorRole = MerchantRole.of("OPERATOR");
        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, applicantId, targetUserId, operatorRole, now.plusSeconds(86400)
        );

        MerchantMemberResult result = service.execute(command);

        assertThat(result.role()).isEqualTo("OPERATOR");
        assertThat(result.status()).isEqualTo("INVITED");
    }

    @Test
    void invite_byAdminMember_shouldSucceed() {
        MerchantAccount merchant = activeMerchant();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(members.existsByMerchantIdAndUserId(merchantId, targetUserId)).thenReturn(false);

        MerchantMember adminMember = new MerchantMember(
                new CommonId("mem-admin"), merchantId, adminMemberUserId,
                MerchantRole.merchantAdmin(), MemberStatus.ACTIVE, applicantId, null, now, now, now, 0
        );
        when(members.findByMerchantIdAndUserId(merchantId, adminMemberUserId)).thenReturn(Optional.of(adminMember));

        MerchantRole operatorRole = MerchantRole.of("OPERATOR");
        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, adminMemberUserId, targetUserId, operatorRole, now.plusSeconds(86400)
        );

        MerchantMemberResult result = service.execute(command);

        assertThat(result.role()).isEqualTo("OPERATOR");
    }

    @Test
    void invite_byNonAdminMember_shouldFailUnauthorized() {
        MerchantAccount merchant = activeMerchant();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));

        MerchantMember nonAdminMember = new MerchantMember(
                new CommonId("mem-non-admin"), merchantId, nonAdminUserId,
                MerchantRole.of("VIEWER"), MemberStatus.ACTIVE, applicantId, null, now, now, now, 0
        );
        when(members.findByMerchantIdAndUserId(merchantId, nonAdminUserId)).thenReturn(Optional.of(nonAdminMember));

        MerchantRole operatorRole = MerchantRole.of("OPERATOR");
        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, nonAdminUserId, targetUserId, operatorRole, now.plusSeconds(86400)
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantServiceException.class);
    }

    @Test
    void invite_whenMerchantNotOperational_shouldFail() {
        MerchantAccount draftMerchant = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.FIRST_PARTY_RETAILER, "US", "Test Merchant", now
        );
        when(merchants.findById(merchantId)).thenReturn(Optional.of(draftMerchant));

        MerchantRole operatorRole = MerchantRole.of("OPERATOR");
        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, applicantId, targetUserId, operatorRole, now.plusSeconds(86400)
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void invite_onActiveC2CSeller_shouldFailTeamManagementNotSupported() {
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
        when(merchants.findById(merchantId)).thenReturn(Optional.of(c2cMerchant));

        MerchantRole operatorRole = MerchantRole.of("OPERATOR");
        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, applicantId, targetUserId, operatorRole, now.plusSeconds(86400)
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource().code())
                        .isEqualTo("mer.domain.team_management_not_supported"));
    }

    @Test
    void invite_whenDuplicateMember_shouldFail() {
        MerchantAccount merchant = activeMerchant();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(members.existsActiveOrInvitedByMerchantIdAndUserId(merchantId, targetUserId)).thenReturn(true);

        MerchantRole operatorRole = MerchantRole.of("OPERATOR");
        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, applicantId, targetUserId, operatorRole, now.plusSeconds(86400)
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void invite_byEmail_shouldResolveUserAndCreateInviteWithEmail() {
        MerchantAccount merchant = activeMerchant();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(userDirectory.findByEmail("staff@store.test"))
                .thenReturn(Optional.of(new UserDirectoryEntry(targetUserId.getValue(), "staff@store.test")));
        when(members.findByMerchantIdAndUserId(merchantId, targetUserId)).thenReturn(Optional.empty());

        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, applicantId, null, "staff@store.test", MerchantRole.of("OPERATOR"), now.plusSeconds(86400)
        );

        MerchantMemberResult result = service.execute(command);

        assertThat(result.userId()).isEqualTo(targetUserId.getValue());
        assertThat(result.email()).isEqualTo("staff@store.test");
        assertThat(result.role()).isEqualTo("OPERATOR");
        assertThat(result.status()).isEqualTo("INVITED");
    }

    @Test
    void invite_asMerchantAdmin_shouldSucceed() {
        MerchantAccount merchant = activeMerchant();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(members.findByMerchantIdAndUserId(merchantId, targetUserId)).thenReturn(Optional.empty());

        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, applicantId, targetUserId, MerchantRole.merchantAdmin(), now.plusSeconds(86400)
        );

        MerchantMemberResult result = service.execute(command);

        assertThat(result.role()).isEqualTo("MERCHANT_ADMIN");
        assertThat(result.status()).isEqualTo("INVITED");
    }

    @Test
    void invite_whenRemovedMemberExists_shouldReinviteExistingMember() {
        MerchantAccount merchant = activeMerchant();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        MerchantMember removedMember = new MerchantMember(
                new CommonId("mem-removed"), merchantId, targetUserId,
                MerchantRole.of("OPERATOR"), MemberStatus.REMOVED, applicantId, null, now, now, now, 1
        );
        when(members.findByMerchantIdAndUserId(merchantId, targetUserId)).thenReturn(Optional.of(removedMember));

        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, applicantId, targetUserId, MerchantRole.merchantAdmin(), now.plusSeconds(86400)
        );

        MerchantMemberResult result = service.execute(command);

        assertThat(result.memberId()).isEqualTo("mem-removed");
        assertThat(result.status()).isEqualTo("INVITED");
        assertThat(result.role()).isEqualTo("MERCHANT_ADMIN");
    }

    @Test
    void invite_withUnknownCustomRole_shouldFailRoleNotFound() {
        MerchantAccount merchant = activeMerchant();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(roleDirectory.findAssignableRole("UNKNOWN_ROLE")).thenReturn(Optional.empty());

        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, applicantId, targetUserId, MerchantRole.of("UNKNOWN_ROLE"), now.plusSeconds(86400)
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantServiceException.class);
    }

    private MerchantAccount activeMerchant() {
        MerchantAccount merchant = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.FIRST_PARTY_RETAILER, "US", "Test Merchant", now
        );
        merchant.updateProfile(
                new MerchantName("Legal Name", "Test Merchant"),
                new BusinessRegistration("MM", "REG-001"),
                new ContactInformation("owner@example.com", "+959123456789"),
                new RegisteredAddress("1 Main Road", null, "Yangon", "Yangon", "11181", "MM"),
                now
        );
        merchant.submit(applicantId, now);
        merchant.approve(new CommonId("reviewer"), now);
        return merchant;
    }
}
