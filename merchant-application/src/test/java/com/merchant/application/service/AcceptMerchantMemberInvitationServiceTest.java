package com.merchant.application.service;

import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.merchant.application.model.write.AcceptMerchantMemberInvitationCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort.AcceptInvitationRequest;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort.AcceptedInvitationEntry;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort;
import com.merchant.application.security.MerchantScopeManifest;
import com.merchant.domain.aggregate.MerchantMember;
import com.merchant.domain.enums.MemberStatus;
import com.merchant.domain.port.outbound.MerchantMemberRepository;
import com.merchant.domain.valueobject.MerchantRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AcceptMerchantMemberInvitationServiceTest {
    private final CommonId merchantId = new CommonId("mer-1");
    private final CommonId invitationId = new CommonId("inv-1");
    private final CommonId actorUserId = new CommonId("usr-staff");
    private final CommonId inviterUserId = new CommonId("usr-owner");

    private MerchantMemberRepository members;
    private IdentityAccessInvitationPort invitationPort;
    private IdGenerator ids;
    private MerchantUserDirectoryPort userDirectory;
    private AcceptMerchantMemberInvitationService service;

    @BeforeEach
    void setUp() {
        members = Mockito.mock(MerchantMemberRepository.class);
        invitationPort = Mockito.mock(IdentityAccessInvitationPort.class);
        ids = Mockito.mock(IdGenerator.class);
        userDirectory = Mockito.mock(MerchantUserDirectoryPort.class);
        service = new AcceptMerchantMemberInvitationService(members, invitationPort, ids, userDirectory);

        when(ids.generateId()).thenReturn(new CommonId("mem-new"));
        when(ids.convertIdFrom(merchantId.getValue())).thenReturn(merchantId);
        when(ids.convertIdFrom(inviterUserId.getValue())).thenReturn(inviterUserId);
        when(members.save(any(MerchantMember.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void execute_withInvitationId_acceptsViaIdentityAndReturnsActiveMember() {
        AcceptedInvitationEntry accepted = new AcceptedInvitationEntry(
                "assign-1",
                actorUserId.getValue(),
                "OPERATOR",
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                merchantId.getValue(),
                inviterUserId.getValue()
        );
        when(invitationPort.acceptInvitation(any(AcceptInvitationRequest.class))).thenReturn(accepted);
        MerchantMember activatedByListener = MerchantMember.activateFromInvitation(
                new CommonId("mem-1"),
                merchantId,
                actorUserId,
                MerchantRole.of("OPERATOR"),
                inviterUserId,
                Instant.now()
        );
        when(members.findByMerchantIdAndUserId(merchantId, actorUserId)).thenReturn(Optional.of(activatedByListener));

        AcceptMerchantMemberInvitationCommand command = new AcceptMerchantMemberInvitationCommand(
                merchantId,
                invitationId,
                null,
                actorUserId,
                "staff@store.test"
        );

        MerchantMemberResult result = service.execute(command);

        assertThat(result.memberId()).isEqualTo("mem-1");
        assertThat(result.status()).isEqualTo(MemberStatus.ACTIVE.name());
        assertThat(result.role()).isEqualTo("OPERATOR");
        assertThat(result.email()).isEqualTo("staff@store.test");

        ArgumentCaptor<AcceptInvitationRequest> captor = ArgumentCaptor.forClass(AcceptInvitationRequest.class);
        verify(invitationPort).acceptInvitation(captor.capture());
        AcceptInvitationRequest sent = captor.getValue();
        assertThat(sent.invitationId()).isEqualTo("inv-1");
        assertThat(sent.acceptanceToken()).isNull();
        assertThat(sent.expectedScopeKey()).isEqualTo(MerchantScopeManifest.ACCOUNT_SCOPE_KEY);
        assertThat(sent.expectedScopeId()).isEqualTo("mer-1");
    }

    @Test
    void execute_withToken_resolvesMerchantFromAcceptedAssignmentAndActivatesMemberIfAbsent() {
        AcceptedInvitationEntry accepted = new AcceptedInvitationEntry(
                "assign-2",
                actorUserId.getValue(),
                "SUPERVISOR",
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                merchantId.getValue(),
                inviterUserId.getValue()
        );
        when(invitationPort.acceptInvitation(any(AcceptInvitationRequest.class))).thenReturn(accepted);
        when(members.findByMerchantIdAndUserId(merchantId, actorUserId)).thenReturn(Optional.empty());

        AcceptMerchantMemberInvitationCommand command = new AcceptMerchantMemberInvitationCommand(
                null,
                null,
                "secret-token",
                actorUserId,
                "staff@store.test"
        );

        MerchantMemberResult result = service.execute(command);

        assertThat(result.memberId()).isEqualTo("mem-new");
        assertThat(result.merchantId()).isEqualTo("mer-1");
        assertThat(result.status()).isEqualTo(MemberStatus.ACTIVE.name());
        assertThat(result.role()).isEqualTo("SUPERVISOR");
        verify(members).save(any(MerchantMember.class));
    }
}
