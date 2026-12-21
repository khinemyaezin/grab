package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.AcceptMerchantMemberInvitationCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.port.inbound.AcceptMerchantMemberInvitationUseCase;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort.AcceptInvitationRequest;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort.AcceptedInvitationEntry;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort.UserDirectoryEntry;
import com.merchant.application.security.MerchantScopeManifest;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.MerchantMember;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.MerchantMemberRepository;
import com.merchant.domain.valueobject.MerchantRole;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@RequiredArgsConstructor
public class AcceptMerchantMemberInvitationService implements AcceptMerchantMemberInvitationUseCase {
    private final MerchantAccountRepository merchants;
    private final MerchantMemberRepository members;
    private final IdentityAccessInvitationPort invitationPort;
    private final IdGenerator ids;
    private final MerchantUserDirectoryPort userDirectory;

    @Override
    public MerchantMemberResult execute(AcceptMerchantMemberInvitationCommand command) {
        if (command.merchantId() != null && merchants != null) {
            requireStoreReadyForTeam(command.merchantId());
        }
        IdentityAccessInvitationPort requiredInvitationPort = Objects.requireNonNull(
                invitationPort,
                "IdentityAccessInvitationPort is required"
        );
        String invitationId = command.memberId() == null ? null : command.memberId().getValue();
        String expectedScopeId = command.merchantId() == null ? null : command.merchantId().getValue();
        String expectedScopeKey = expectedScopeId == null ? null : MerchantScopeManifest.ACCOUNT_SCOPE_KEY;
        String actorUserIdValue = command.actorUserId().getValue();

        AcceptInvitationRequest acceptRequest = new AcceptInvitationRequest(
                invitationId,
                command.acceptanceToken(),
                expectedScopeKey,
                expectedScopeId,
                actorUserIdValue,
                command.actorEmail()
        );
        AcceptedInvitationEntry accepted = requiredInvitationPort.acceptInvitation(acceptRequest);

        Id resolvedMerchantId = command.merchantId() != null
                ? command.merchantId()
                : ids.convertIdFrom(accepted.scopeId());
        if (command.merchantId() == null && merchants != null) {
            requireStoreReadyForTeam(resolvedMerchantId);
        }
        Id resolvedUserId = command.actorUserId();
        Id invitedBy = accepted.invitedBy() == null ? null : ids.convertIdFrom(accepted.invitedBy());
        MerchantRole role = MerchantRole.of(accepted.roleCode());
        MerchantMember activeMember = activateOrCreate(resolvedMerchantId, resolvedUserId, role, invitedBy);
        String email = resolveEmail(command.actorEmail(), actorUserIdValue);
        return MerchantMemberResult.from(activeMember, email);
    }

    private void requireStoreReadyForTeam(Id merchantId) {
        Optional<MerchantAccount> found = merchants.findById(merchantId);
        MerchantAccount merchant = found.orElseThrow(() -> merchantNotFound(merchantId));
        merchant.requireReadyForTeamManagement();
    }

    private static MerchantServiceException merchantNotFound(Id merchantId) {
        String merchantIdValue = merchantId.getValue();
        MerchantServiceError error = new MerchantServiceError.MerchantNotFound(merchantIdValue);
        return new MerchantServiceException(error, "Merchant account not found");
    }

    private MerchantMember activateOrCreate(Id merchantId, Id userId, MerchantRole role, Id invitedBy) {
        Optional<MerchantMember> existingOptional = members.findByMerchantIdAndUserId(merchantId, userId);
        Instant now = Instant.now();
        if (existingOptional.isPresent()) {
            MerchantMember existing = existingOptional.get();
            if (existing.isActive()) {
                return existing;
            }
            existing.activateFromInvitation(role, invitedBy, now);
            return members.save(existing);
        }
        MerchantMember created = MerchantMember.activateFromInvitation(
                ids.generateId(),
                merchantId,
                userId,
                role,
                invitedBy,
                now
        );
        return members.save(created);
    }

    private String resolveEmail(String suppliedEmail, String userId) {
        if (suppliedEmail != null && !suppliedEmail.isBlank()) {
            return suppliedEmail;
        }
        if (userDirectory == null || userId == null || userId.isBlank()) {
            return null;
        }
        Map<String, UserDirectoryEntry> entries = userDirectory.findByUserIds(Set.of(userId));
        UserDirectoryEntry entry = entries.get(userId);
        return entry == null ? null : entry.email();
    }
}
