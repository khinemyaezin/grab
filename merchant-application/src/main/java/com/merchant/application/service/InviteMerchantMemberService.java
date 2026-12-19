package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.InviteMerchantMemberCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.port.inbound.InviteMerchantMemberUseCase;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort.CreateInvitationRequest;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort.InvitationEntry;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort.UserDirectoryEntry;
import com.merchant.application.security.MerchantAdminAccessProfile;
import com.merchant.application.security.MerchantScopeManifest;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.MerchantMember;
import com.merchant.domain.enums.AccessProvisioningStatus;
import com.merchant.domain.enums.MemberStatus;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.MerchantMemberRepository;
import com.merchant.domain.service.MerchantTeamGovernanceService;
import com.merchant.domain.valueobject.MerchantRole;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@RequiredArgsConstructor
public class InviteMerchantMemberService implements InviteMerchantMemberUseCase {

    private final MerchantAccountRepository merchants;
    private final MerchantMemberRepository members;
    private final IdGenerator ids;
    private final MerchantUserDirectoryPort userDirectory;
    private final IdentityAccessInvitationPort invitationPort;
    private final MerchantTeamGovernanceService teamGovernance;

    @Override
    public MerchantMemberResult execute(InviteMerchantMemberCommand command) {
        Id merchantId = command.merchantId();
        String merchantIdValue = merchantId.getValue();
        MerchantAccount merchant = merchants.findById(merchantId)
                .orElseThrow(() -> notFound(merchantId));
        merchant.requireReadyForTeamManagement();

        MerchantRole targetRole = requireRole(command.role());
        Optional<MerchantMember> actorMember = members.findByMerchantIdAndUserId(merchantId, command.actorId());
        MerchantRole actorRole = teamGovernance.authorizeInvite(merchant, command.actorId(), actorMember, targetRole);
        Set<String> actorRoles = command.actorRoleCodes() != null && !command.actorRoleCodes().isEmpty()
                ? command.actorRoleCodes()
                : Set.of(MerchantAdminAccessProfile.toRoleCode(actorRole.name()));

        Instant now = Instant.now();
        Instant expiresAt = teamGovernance.resolveInvitationExpiration(command.expiresAt(), now);

        ResolvedTarget target = resolveTarget(command);
        Id targetUserId = target.userId();
        if (targetUserId != null) {
            members.findByMerchantIdAndUserId(merchantId, targetUserId)
                    .ifPresent(MerchantMember::requireNotActive);
        }

        IdentityAccessInvitationPort requiredInvitationPort = Objects.requireNonNull(
                invitationPort,
                "IdentityAccessInvitationPort is required"
        );
        String targetEmail = target.email();
        if (targetEmail == null || targetEmail.isBlank()) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvalidField("email"),
                    "Target email is required for invitation"
            );
        }

        String roleCode = MerchantAdminAccessProfile.toRoleCode(targetRole.name());
        CreateInvitationRequest invitationRequest = new CreateInvitationRequest(
                targetEmail,
                roleCode,
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                merchantIdValue,
                expiresAt,
                command.actorId().getValue(),
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                merchantIdValue,
                actorRoles
        );
        InvitationEntry created = requiredInvitationPort.createInvitation(invitationRequest);
        Instant createdAt = created.createdAt() != null ? created.createdAt() : now;
        String resolvedUserId = targetUserId == null ? null : targetUserId.getValue();
        return new MerchantMemberResult(
                created.invitationId(),
                merchantIdValue,
                resolvedUserId,
                created.inviteeEmail(),
                created.roleCode(),
                MemberStatus.INVITED.name(),
                created.invitedBy(),
                created.expiresAt(),
                null,
                createdAt,
                createdAt,
                0L,
                AccessProvisioningStatus.PENDING.name(),
                null
        );
    }

    private static MerchantRole requireRole(MerchantRole requestedRole) {
        if (requestedRole == null) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvalidField("role"),
                    "Role is required"
            );
        }
        return requestedRole.isAdmin() ? MerchantRole.merchantAdmin() : requestedRole;
    }

    private ResolvedTarget resolveTarget(InviteMerchantMemberCommand command) {
        Id suppliedUserId = command.targetUserId();
        String suppliedEmail = command.targetEmail();
        if (suppliedEmail != null && !suppliedEmail.isBlank()) {
            String normalizedEmail = suppliedEmail.trim().toLowerCase(Locale.ROOT);
            if (userDirectory == null) {
                return new ResolvedTarget(suppliedUserId, normalizedEmail);
            }
            Optional<UserDirectoryEntry> foundUser = userDirectory.findByEmail(normalizedEmail);
            if (foundUser.isPresent()) {
                UserDirectoryEntry entry = foundUser.get();
                Id resolvedId = ids.convertIdFrom(entry.userId());
                return new ResolvedTarget(resolvedId, entry.email());
            }
            return new ResolvedTarget(suppliedUserId, normalizedEmail);
        }
        if (suppliedUserId == null) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvalidField("email"),
                    "Target email or user ID is required"
            );
        }
        String resolvedEmail = resolveEmailForUserId(suppliedUserId.getValue());
        if (resolvedEmail == null || resolvedEmail.isBlank()) {
            throw userNotFoundByEmail(suppliedUserId.getValue());
        }
        return new ResolvedTarget(suppliedUserId, resolvedEmail);
    }

    private String resolveEmailForUserId(String userId) {
        if (userDirectory == null || userId == null || userId.isBlank()) {
            return null;
        }
        Map<String, UserDirectoryEntry> entries = userDirectory.findByUserIds(Set.of(userId));
        UserDirectoryEntry entry = entries.get(userId);
        return entry == null ? null : entry.email();
    }

    private static MerchantServiceException notFound(Id merchantId) {
        return new MerchantServiceException(
                new MerchantServiceError.MerchantNotFound(merchantId.getValue()),
                "Merchant account not found"
        );
    }

    private static MerchantServiceException userNotFoundByEmail(String email) {
        return new MerchantServiceException(
                new MerchantServiceError.UserNotFoundByEmail(email),
                "No registered user found with email: " + email
        );
    }

    private record ResolvedTarget(Id userId, String email) {
    }
}
