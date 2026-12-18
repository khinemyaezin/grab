package com.merchant.application.service;

import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.InviteMerchantMemberCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort.CreateInvitationRequest;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort.InvitationEntry;
import com.merchant.application.port.outbound.MerchantRoleDirectoryPort;
import com.merchant.application.port.outbound.MerchantRoleDirectoryPort.RoleDirectoryEntry;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort.UserDirectoryEntry;
import com.merchant.application.security.MerchantScopeManifest;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.MerchantMember;
import com.merchant.domain.enums.MemberStatus;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.MerchantMemberRepository;
import com.merchant.domain.valueobject.BusinessRegistration;
import com.merchant.domain.valueobject.ContactInformation;
import com.merchant.domain.valueobject.MerchantName;
import com.merchant.domain.valueobject.MerchantRole;
import com.merchant.domain.valueobject.RegisteredAddress;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
    private IdentityAccessInvitationPort invitationPort;
    private InviteMerchantMemberService service;

    @BeforeEach
    void setUp() {
        merchants = Mockito.mock(MerchantAccountRepository.class);
        members = Mockito.mock(MerchantMemberRepository.class);
        ids = Mockito.mock(IdGenerator.class);
        userDirectory = Mockito.mock(MerchantUserDirectoryPort.class);
        roleDirectory = Mockito.mock(MerchantRoleDirectoryPort.class);
        invitationPort = Mockito.mock(IdentityAccessInvitationPort.class);
        service = new InviteMerchantMemberService(
                merchants, members, ids, userDirectory, roleDirectory, invitationPort
        );

        when(ids.generateId()).thenReturn(new CommonId("new-member-id"));
        when(ids.convertIdFrom(targetUserId.getValue())).thenReturn(targetUserId);
        when(roleDirectory.findRolesByScope(MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()))
                .thenReturn(List.of(
                        new RoleDirectoryEntry("MERCHANT_ADMIN", "SYSTEM", true, true, null, null),
                        new RoleDirectoryEntry("PLATFORM_ADMIN", "SYSTEM", true, true, null, null),
                        new RoleDirectoryEntry("GLOBAL_CUSTOM", "CUSTOM", true, true, null, null),
                        new RoleDirectoryEntry("OPERATOR", "CUSTOM", true, true,
                                MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()),
                        new RoleDirectoryEntry("INACTIVE_ROLE", "CUSTOM", false, true,
                                MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()),
                        new RoleDirectoryEntry("OTHER_MERCHANT_ROLE", "CUSTOM", true, true,
                                MerchantScopeManifest.ACCOUNT_SCOPE_KEY, "mer-other")
                ));
        when(userDirectory.findByUserIds(Set.of(targetUserId.getValue())))
                .thenReturn(Map.of(targetUserId.getValue(), new UserDirectoryEntry(targetUserId.getValue(), "target@store.test")));
        when(invitationPort.createInvitation(any(CreateInvitationRequest.class))).thenAnswer(invocation -> {
            CreateInvitationRequest req = invocation.getArgument(0);
            return new InvitationEntry(
                    "inv-1",
                    req.inviteeEmail(),
                    req.roleCode(),
                    req.scopeKey(),
                    req.scopeId(),
                    "PENDING",
                    req.invitedBy(),
                    req.expiresAt(),
                    now,
                    "raw-token-1"
            );
        });
    }

    @Test
    void invite_byApplicant_shouldDelegateToIdentityInvitationPort() {
        MerchantAccount merchant = activeMerchant();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(members.findByMerchantIdAndUserId(merchantId, targetUserId)).thenReturn(Optional.empty());

        MerchantRole operatorRole = MerchantRole.of("OPERATOR");
        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, applicantId, targetUserId, null, operatorRole, now.plusSeconds(86400), Set.of(),
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()
        );

        MerchantMemberResult result = service.execute(command);

        assertThat(result.memberId()).isEqualTo("inv-1");
        assertThat(result.role()).isEqualTo("OPERATOR");
        assertThat(result.status()).isEqualTo("INVITED");
        assertThat(result.email()).isEqualTo("target@store.test");
        verify(members, never()).save(any(MerchantMember.class));

        ArgumentCaptor<CreateInvitationRequest> captor = ArgumentCaptor.forClass(CreateInvitationRequest.class);
        verify(invitationPort).createInvitation(captor.capture());
        CreateInvitationRequest sent = captor.getValue();
        assertThat(sent.scopeKey()).isEqualTo(MerchantScopeManifest.ACCOUNT_SCOPE_KEY);
        assertThat(sent.scopeId()).isEqualTo(merchantId.getValue());
        assertThat(sent.roleCode()).isEqualTo("OPERATOR");
        assertThat(sent.actorRoleCodes()).containsExactly("MERCHANT_ADMIN");
    }

    @Test
    void invite_byAdminMember_shouldSucceed() {
        MerchantAccount merchant = activeMerchant();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(members.findByMerchantIdAndUserId(merchantId, targetUserId)).thenReturn(Optional.empty());

        MerchantMember adminMember = new MerchantMember(
                new CommonId("mem-admin"), merchantId, adminMemberUserId,
                MerchantRole.merchantAdmin(), MemberStatus.ACTIVE, applicantId, null, now, now, now, 0
        );
        when(members.findByMerchantIdAndUserId(merchantId, adminMemberUserId)).thenReturn(Optional.of(adminMember));

        MerchantRole operatorRole = MerchantRole.of("OPERATOR");
        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, adminMemberUserId, targetUserId, null, operatorRole, now.plusSeconds(86400), Set.of(),
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()
        );

        MerchantMemberResult result = service.execute(command);

        assertThat(result.role()).isEqualTo("OPERATOR");
        assertThat(result.status()).isEqualTo("INVITED");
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
                merchantId, nonAdminUserId, targetUserId, null, operatorRole, now.plusSeconds(86400), Set.of(),
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantServiceException.class);
        verify(invitationPort, never()).createInvitation(any());
    }

    @Test
    void invite_whenMerchantNotOperational_shouldFail() {
        MerchantAccount draftMerchant = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.FIRST_PARTY_RETAILER, "US", "Test Merchant", now
        );
        when(merchants.findById(merchantId)).thenReturn(Optional.of(draftMerchant));

        MerchantRole operatorRole = MerchantRole.of("OPERATOR");
        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, applicantId, targetUserId, null, operatorRole, now.plusSeconds(86400), Set.of(),
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()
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
                merchantId, applicantId, targetUserId, null, operatorRole, now.plusSeconds(86400), Set.of(),
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource().code())
                        .isEqualTo("mer.domain.team_management_not_supported"));
    }

    @Test
    void invite_whenAlreadyActiveMember_shouldFailDuplicate() {
        MerchantAccount merchant = activeMerchant();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        MerchantMember activeMember = new MerchantMember(
                new CommonId("mem-active"), merchantId, targetUserId,
                MerchantRole.of("OPERATOR"), MemberStatus.ACTIVE, applicantId, null, now, now, now, 1
        );
        when(members.findByMerchantIdAndUserId(merchantId, targetUserId)).thenReturn(Optional.of(activeMember));

        MerchantRole operatorRole = MerchantRole.of("OPERATOR");
        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, applicantId, targetUserId, null, operatorRole, now.plusSeconds(86400), Set.of(),
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class);
        verify(invitationPort, never()).createInvitation(any());
    }

    @Test
    void invite_byEmail_forRegisteredUser_shouldCreateIdentityInvitation() {
        MerchantAccount merchant = activeMerchant();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(userDirectory.findByEmail("staff@store.test"))
                .thenReturn(Optional.of(new UserDirectoryEntry(targetUserId.getValue(), "staff@store.test")));
        when(members.findByMerchantIdAndUserId(merchantId, targetUserId)).thenReturn(Optional.empty());

        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, applicantId, null, "staff@store.test", MerchantRole.of("OPERATOR"), now.plusSeconds(86400), Set.of(),
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()
        );

        MerchantMemberResult result = service.execute(command);

        assertThat(result.userId()).isEqualTo(targetUserId.getValue());
        assertThat(result.email()).isEqualTo("staff@store.test");
        assertThat(result.role()).isEqualTo("OPERATOR");
        assertThat(result.status()).isEqualTo("INVITED");
    }

    @Test
    void invite_byEmail_forUnregisteredUser_shouldCreateIdentityInvitation() {
        MerchantAccount merchant = activeMerchant();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(userDirectory.findByEmail("newcomer@store.test")).thenReturn(Optional.empty());

        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, applicantId, null, "NEWCOMER@store.test", MerchantRole.of("OPERATOR"), now.plusSeconds(86400), Set.of(),
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()
        );

        MerchantMemberResult result = service.execute(command);

        assertThat(result.memberId()).isEqualTo("inv-1");
        assertThat(result.userId()).isNull();
        assertThat(result.email()).isEqualTo("newcomer@store.test");
        assertThat(result.role()).isEqualTo("OPERATOR");
        assertThat(result.status()).isEqualTo("INVITED");
        verify(members, never()).save(any());
    }

    @Test
    void invite_whenRemovedMemberExists_shouldCreateNewIdentityInvitation() {
        MerchantAccount merchant = activeMerchant();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        MerchantMember removedMember = new MerchantMember(
                new CommonId("mem-removed"), merchantId, targetUserId,
                MerchantRole.of("OPERATOR"), MemberStatus.REMOVED, applicantId, null, now, now, now, 1
        );
        when(members.findByMerchantIdAndUserId(merchantId, targetUserId)).thenReturn(Optional.of(removedMember));

        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, applicantId, targetUserId, null, MerchantRole.merchantAdmin(), now.plusSeconds(86400), Set.of(),
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()
        );

        MerchantMemberResult result = service.execute(command);

        assertThat(result.memberId()).isEqualTo("inv-1");
        assertThat(result.status()).isEqualTo("INVITED");
        assertThat(result.role()).isEqualTo("MERCHANT_ADMIN");
        verify(members, never()).save(any());
    }

    @Test
    void invite_withUnknownOrNonMerchantRoles_shouldFailRoleNotFound() {
        MerchantAccount merchant = activeMerchant();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));

        for (String rejectedRole : List.of("UNKNOWN_ROLE", "PLATFORM_ADMIN", "GLOBAL_CUSTOM", "INACTIVE_ROLE", "OTHER_MERCHANT_ROLE")) {
            InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                    merchantId, applicantId, targetUserId, null, MerchantRole.of(rejectedRole), now.plusSeconds(86400), Set.of(),
                    MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()
            );

            assertThatThrownBy(() -> service.execute(command))
                    .isInstanceOf(MerchantServiceException.class);
        }
    }

    @Test
    void invite_withExplicitAccessContextScope_shouldLookupRolesByScopeAndPropagateRequestScope() {
        MerchantAccount merchant = activeMerchant();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(members.findByMerchantIdAndUserId(merchantId, targetUserId)).thenReturn(Optional.empty());
        when(roleDirectory.findRolesByScope("merchant.storefront", "sf-1"))
                .thenReturn(List.of(
                        new RoleDirectoryEntry("CASHIER", "CUSTOM", true, true, "merchant.storefront", "sf-1")
                ));

        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId,
                applicantId,
                targetUserId,
                null,
                MerchantRole.of("CASHIER"),
                now.plusSeconds(86400),
                Set.of("MERCHANT_ADMIN"),
                "merchant.storefront",
                "sf-1"
        );

        MerchantMemberResult result = service.execute(command);

        assertThat(result.role()).isEqualTo("CASHIER");
        assertThat(result.status()).isEqualTo("INVITED");
        verify(roleDirectory).findRolesByScope("merchant.storefront", "sf-1");

        ArgumentCaptor<CreateInvitationRequest> captor = ArgumentCaptor.forClass(CreateInvitationRequest.class);
        verify(invitationPort).createInvitation(captor.capture());
        CreateInvitationRequest sent = captor.getValue();
        assertThat(sent.scopeKey()).isEqualTo("merchant.storefront");
        assertThat(sent.scopeId()).isEqualTo("sf-1");
        assertThat(sent.actorScopeKey()).isEqualTo("merchant.storefront");
        assertThat(sent.actorScopeId()).isEqualTo("sf-1");
        assertThat(sent.roleCode()).isEqualTo("CASHIER");
    }

    @Test
    void invite_withMissingOrPartialScope_shouldFailInvalidField() {
        MerchantAccount merchant = activeMerchant();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));

        InviteMerchantMemberCommand missingScopeId = new InviteMerchantMemberCommand(
                merchantId,
                applicantId,
                targetUserId,
                null,
                MerchantRole.of("OPERATOR"),
                now.plusSeconds(86400),
                Set.of(),
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                null
        );

        assertThatThrownBy(() -> service.execute(missingScopeId))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource().code())
                        .isEqualTo("mer.domain.field_invalid"));

        InviteMerchantMemberCommand missingBoth = new InviteMerchantMemberCommand(
                merchantId,
                applicantId,
                targetUserId,
                null,
                MerchantRole.of("OPERATOR"),
                now.plusSeconds(86400),
                Set.of(),
                null,
                null
        );

        assertThatThrownBy(() -> service.execute(missingBoth))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource().code())
                        .isEqualTo("mer.domain.field_invalid"));
        verify(invitationPort, never()).createInvitation(any());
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
