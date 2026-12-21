package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.model.write.RemoveMerchantMemberCommand;
import com.merchant.application.port.inbound.RemoveMerchantMemberUseCase;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort.CancelInvitationRequest;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort.InvitationEntry;
import com.merchant.application.security.MerchantAdminAccessProfile;
import com.merchant.application.security.MerchantScopeManifest;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.MerchantMember;
import com.merchant.domain.enums.MemberStatus;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.MerchantMemberRepository;
import com.merchant.domain.service.MerchantTeamGovernanceService;
import com.merchant.domain.valueobject.MerchantRole;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

@RequiredArgsConstructor
public class RemoveMerchantMemberService implements RemoveMerchantMemberUseCase {
    private final MerchantAccountRepository merchants;
    private final MerchantMemberRepository members;
    private final MerchantTeamGovernanceService teamGovernance;
    private final IdentityAccessInvitationPort invitationPort;

    @Override
    public MerchantMemberResult execute(RemoveMerchantMemberCommand command) {
        Id merchantId = command.merchantId();
        MerchantAccount merchant = merchants.findByIdForUpdate(merchantId)
                .orElseThrow(() -> notFound(merchantId));
        merchant.requireReadyForTeamManagement();

        Optional<MerchantMember> memberOptional = members.findById(command.memberId());
        if (memberOptional.isEmpty()) {
            return cancelPendingInvitation(merchant, command);
        }

        MerchantMember member = memberOptional.get();
        member.requireBelongsTo(merchantId);

        Optional<MerchantMember> actorMember = members.findByMerchantIdAndUserId(merchantId, command.actorId());
        teamGovernance.authorizeMemberRemoval(merchant, command.actorId(), actorMember, member);

        long activeAdminCount = members.countActiveAdmins(merchantId);
        member.remove(activeAdminCount, Instant.now());
        MerchantMember saved = members.save(member);
        return MerchantMemberResult.from(saved);
    }

    private MerchantMemberResult cancelPendingInvitation(
            MerchantAccount merchant,
            RemoveMerchantMemberCommand command
    ) {
        Id merchantId = merchant.getId();
        Optional<MerchantMember> actorMember = members.findByMerchantIdAndUserId(merchantId, command.actorId());
        MerchantRole actorRole = teamGovernance.authorizeInvitationCancellation(merchant, command.actorId(), actorMember);
        Set<String> actorRoles = command.actorRoleCodes() != null && !command.actorRoleCodes().isEmpty()
                ? command.actorRoleCodes()
                : Set.of(MerchantAdminAccessProfile.toRoleCode(actorRole.name()));
        CancelInvitationRequest cancelRequest = new CancelInvitationRequest(
                command.memberId().getValue(),
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                merchantId.getValue(),
                actorRoles
        );
        InvitationEntry cancelled = invitationPort.cancelInvitation(cancelRequest);
        Instant now = Instant.now();
        Instant createdAt = cancelled.createdAt() != null ? cancelled.createdAt() : now;
        return new MerchantMemberResult(
                cancelled.invitationId(),
                merchantId.getValue(),
                null,
                cancelled.inviteeEmail(),
                cancelled.roleCode(),
                cancelled.status() != null ? cancelled.status() : "CANCELLED",
                cancelled.invitedBy(),
                cancelled.expiresAt(),
                null,
                createdAt,
                now,
                0L,
                null,
                null
        );
    }

    private static MerchantServiceException notFound(Id merchantId) {
        return new MerchantServiceException(
                new MerchantServiceError.MerchantNotFound(merchantId.getValue()),
                "Merchant account not found"
        );
    }
}
