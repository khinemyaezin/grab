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
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.policy.MerchantOwnershipPolicy;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.MerchantMemberRepository;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

@RequiredArgsConstructor
public class RemoveMerchantMemberService implements RemoveMerchantMemberUseCase {
    private final MerchantAccountRepository merchants;
    private final MerchantMemberRepository members;
    private final MerchantOwnershipPolicy ownershipPolicy;
    private final IdentityAccessInvitationPort invitationPort;

    @Override
    public MerchantMemberResult execute(RemoveMerchantMemberCommand command) {
        MerchantAccount merchant = merchants.findById(command.merchantId())
                .orElseThrow(() -> notFound(command.merchantId()));

        Optional<MerchantMember> memberOptional = members.findById(command.memberId());
        if (memberOptional.isEmpty()) {
            return cancelPendingInvitation(merchant, command);
        }

        MerchantMember member = memberOptional.get();
        if (!member.getMerchantId().equals(command.merchantId())) {
            throw new MerchantDomainException(
                    new MerchantDomainError.ApplicantAccessForbidden(command.merchantId().getValue()),
                    "Member does not belong to specified merchant"
            );
        }

        requireCanRemove(merchant, command.actorId(), member);

        if (member.isActive() && member.isAdmin()) {
            long activeAdminCount = members.countActiveAdmins(command.merchantId());
            ownershipPolicy.requireNotSoleAdmin(member, activeAdminCount);
        }

        member.remove(Instant.now());
        MerchantMember saved = members.save(member);
        return MerchantMemberResult.from(saved);
    }

    private MerchantMemberResult cancelPendingInvitation(
            MerchantAccount merchant,
            RemoveMerchantMemberCommand command
    ) {
        Set<String> actorRoles = requireAdminForCancel(merchant, command.actorId(), command.actorRoleCodes());
        CancelInvitationRequest cancelRequest = new CancelInvitationRequest(
                command.memberId().getValue(),
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                command.merchantId().getValue(),
                actorRoles
        );
        InvitationEntry cancelled = invitationPort.cancelInvitation(cancelRequest);
        Instant now = Instant.now();
        Instant createdAt = cancelled.createdAt() != null ? cancelled.createdAt() : now;
        return new MerchantMemberResult(
                cancelled.invitationId(),
                command.merchantId().getValue(),
                null,
                cancelled.inviteeEmail(),
                cancelled.roleCode(),
                MemberStatus.REMOVED.name(),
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

    private Set<String> requireAdminForCancel(
            MerchantAccount merchant,
            Id actorId,
            Set<String> suppliedActorRoles
    ) {
        if (merchant.isApplicant(actorId)) {
            if (suppliedActorRoles != null && !suppliedActorRoles.isEmpty()) {
                return suppliedActorRoles;
            }
            return Set.of(MerchantAdminAccessProfile.ADMIN_ROLE_CODE);
        }
        MerchantMember actorMember = members.findByMerchantIdAndUserId(merchant.getId(), actorId)
                .filter(member -> member.getStatus().isActive())
                .orElseThrow(() -> unauthorized(actorId, "CANCEL_INVITATION"));
        if (!actorMember.isAdmin()) {
            throw unauthorized(actorId, "CANCEL_INVITATION");
        }
        if (suppliedActorRoles != null && !suppliedActorRoles.isEmpty()) {
            return suppliedActorRoles;
        }
        return Set.of(MerchantAdminAccessProfile.toRoleCode(actorMember.getRole().name()));
    }

    private void requireCanRemove(MerchantAccount merchant, Id actorId, MerchantMember targetMember) {
        if (targetMember.getUserId().equals(actorId)) {
            return;
        }

        if (merchant.isApplicant(actorId)) {
            return;
        }

        MerchantMember actorMember = members.findByMerchantIdAndUserId(merchant.getId(), actorId)
                .filter(member -> member.getStatus().isActive())
                .orElseThrow(() -> unauthorized(actorId, "REMOVE_MEMBER"));

        if (!actorMember.getRole().canManage(targetMember.getRole())) {
            throw unauthorized(actorId, "REMOVE_MEMBER_" + targetMember.getRole().name());
        }
    }

    private MerchantServiceException notFound(Id merchantId) {
        return new MerchantServiceException(
                new MerchantServiceError.MerchantNotFound(merchantId.getValue()),
                "Merchant account not found"
        );
    }

    private MerchantServiceException unauthorized(Id actorId, String operation) {
        return new MerchantServiceException(
                new MerchantServiceError.UnauthorizedMemberOperation(actorId.getValue(), operation),
                "Actor is not authorized for operation: " + operation
        );
    }
}
