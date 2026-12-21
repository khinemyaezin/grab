package com.merchant.application.service;

import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.merchant.application.model.write.InviteMerchantMemberCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort.CreateInvitationRequest;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort.InvitationEntry;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort.UserDirectoryEntry;
import com.merchant.application.security.MerchantScopeManifest;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.time.Instant;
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
    private IdentityAccessInvitationPort invitationPort;
    private InviteMerchantMemberService service;

    @BeforeEach
    void setUp() {
        merchants = Mockito.mock(MerchantAccountRepository.class);
        members = Mockito.mock(MerchantMemberRepository.class);
        ids = Mockito.mock(IdGenerator.class);
        userDirectory = Mockito.mock(MerchantUserDirectoryPort.class);
        invitationPort = Mockito.mock(IdentityAccessInvitationPort.class);
        service = new InviteMerchantMemberService(
                merchants, members, ids, userDirectory, invitationPort, new MerchantTeamGovernanceService()
        );

        when(ids.generateId()).thenReturn(new CommonId("new-member-id"));
        when(ids.convertIdFrom(targetUserId.getValue())).thenReturn(targetUserId);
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
    void invite_byApplicant_shouldDelegateToIdentityInvitationPortWithCanonicalMerchantScope() {
        when(merchants.findById(merchantId)).thenReturn(Optional.of(activeMerchant()));
        when(members.findByMerchantIdAndUserId(merchantId, targetUserId)).thenReturn(Optional.empty());

        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, applicantId, targetUserId, null, MerchantRole.of("OPERATOR"),
                now.plusSeconds(86400), Set.of(), "merchant.storefront", "sf-untrusted"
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
    void invite_byAdminMember_shouldSucceedAndDefaultExpiryWhenNull() {
        when(merchants.findById(merchantId)).thenReturn(Optional.of(activeMerchant()));
        when(members.findByMerchantIdAndUserId(merchantId, targetUserId)).thenReturn(Optional.empty());

        MerchantMember adminMember = new MerchantMember(
                new CommonId("mem-admin"), merchantId, adminMemberUserId,
                MerchantRole.merchantAdmin(), MemberStatus.ACTIVE, applicantId, null, now, now, now, 0,
                AccessProvisioningStatus.ACTIVE, null
        );
        when(members.findByMerchantIdAndUserId(merchantId, adminMemberUserId)).thenReturn(Optional.of(adminMember));

        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, adminMemberUserId, targetUserId, null, MerchantRole.of("OPERATOR"),
                null, Set.of(), MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()
        );

        MerchantMemberResult result = service.execute(command);

        assertThat(result.role()).isEqualTo("OPERATOR");
        assertThat(result.status()).isEqualTo("INVITED");
        assertThat(result.invitationExpiresAt()).isAfter(now.plusSeconds(86400 * 6));
    }

    @Test
    void invite_byNonAdminMember_shouldFailUnauthorized() {
        when(merchants.findById(merchantId)).thenReturn(Optional.of(activeMerchant()));

        MerchantMember nonAdminMember = new MerchantMember(
                new CommonId("mem-non-admin"), merchantId, nonAdminUserId,
                MerchantRole.of("VIEWER"), MemberStatus.ACTIVE, applicantId, null, now, now, now, 0,
                AccessProvisioningStatus.ACTIVE, null
        );
        when(members.findByMerchantIdAndUserId(merchantId, nonAdminUserId)).thenReturn(Optional.of(nonAdminMember));

        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, nonAdminUserId, targetUserId, null, MerchantRole.of("OPERATOR"),
                now.plusSeconds(86400), Set.of(), MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.UnauthorizedMemberOperation.class));
        verify(invitationPort, never()).createInvitation(any());
    }

    @Test
    void invite_whenMerchantNotOperational_shouldFail() {
        MerchantAccount draftMerchant = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.THIRD_PARTY, "US", "Test Merchant", now
        );
        when(merchants.findById(merchantId)).thenReturn(Optional.of(draftMerchant));

        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, applicantId, targetUserId, null, MerchantRole.of("OPERATOR"),
                now.plusSeconds(86400), Set.of(), MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.MerchantNotOperational.class));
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

        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, applicantId, targetUserId, null, MerchantRole.of("OPERATOR"),
                now.plusSeconds(86400), Set.of(), MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.TeamManagementNotSupported.class));
    }

    @Test
    void invite_whenAlreadyActiveMember_shouldFailDuplicate() {
        when(merchants.findById(merchantId)).thenReturn(Optional.of(activeMerchant()));
        MerchantMember activeMember = new MerchantMember(
                new CommonId("mem-active"), merchantId, targetUserId,
                MerchantRole.of("OPERATOR"), MemberStatus.ACTIVE, applicantId, null, now, now, now, 1,
                AccessProvisioningStatus.ACTIVE, null
        );
        when(members.findByMerchantIdAndUserId(merchantId, targetUserId)).thenReturn(Optional.of(activeMember));

        InviteMerchantMemberCommand command = new InviteMerchantMemberCommand(
                merchantId, applicantId, targetUserId, null, MerchantRole.of("OPERATOR"),
                now.plusSeconds(86400), Set.of(), MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.DuplicateMerchantMember.class));
        verify(invitationPort, never()).createInvitation(any());
    }

    @Test
    void invite_byEmail_forRegisteredAndUnregisteredAndRemoved_shouldCreateIdentityInvitation() {
        when(merchants.findById(merchantId)).thenReturn(Optional.of(activeMerchant()));
        when(userDirectory.findByEmail("staff@store.test"))
                .thenReturn(Optional.of(new UserDirectoryEntry(targetUserId.getValue(), "staff@store.test")));
        when(userDirectory.findByEmail("newcomer@store.test")).thenReturn(Optional.empty());
        MerchantMember removedMember = new MerchantMember(
                new CommonId("mem-removed"), merchantId, targetUserId,
                MerchantRole.of("OPERATOR"), MemberStatus.REMOVED, applicantId, null, now, now, now, 1,
                AccessProvisioningStatus.ACTIVE, null
        );
        when(members.findByMerchantIdAndUserId(merchantId, targetUserId)).thenReturn(Optional.of(removedMember));

        MerchantMemberResult registeredResult = service.execute(new InviteMerchantMemberCommand(
                merchantId, applicantId, null, "staff@store.test", MerchantRole.merchantAdmin(),
                now.plusSeconds(86400), Set.of(), MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()
        ));
        assertThat(registeredResult.userId()).isEqualTo(targetUserId.getValue());
        assertThat(registeredResult.role()).isEqualTo("MERCHANT_ADMIN");

        MerchantMemberResult unregisteredResult = service.execute(new InviteMerchantMemberCommand(
                merchantId, applicantId, null, "NEWCOMER@store.test", MerchantRole.of("OPERATOR"),
                now.plusSeconds(86400), Set.of(), MerchantScopeManifest.ACCOUNT_SCOPE_KEY, merchantId.getValue()
        ));
        assertThat(unregisteredResult.userId()).isNull();
        assertThat(unregisteredResult.email()).isEqualTo("newcomer@store.test");
    }

    private MerchantAccount activeMerchant() {
        MerchantAccount merchant = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.THIRD_PARTY, "US", "Test Merchant", now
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
