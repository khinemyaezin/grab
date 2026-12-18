package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.InviteMerchantMemberCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.policy.MerchantRoleVisibilityPolicy;
import com.merchant.application.port.inbound.InviteMerchantMemberUseCase;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort.CreateInvitationRequest;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort.InvitationEntry;
import com.merchant.application.port.outbound.MerchantRoleDirectoryPort;
import com.merchant.application.port.outbound.MerchantRoleDirectoryPort.RoleDirectoryEntry;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort.UserDirectoryEntry;
import com.merchant.application.security.MerchantAdminAccessProfile;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.MerchantMember;
import com.merchant.domain.enums.AccessProvisioningStatus;
import com.merchant.domain.enums.MemberStatus;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.MerchantMemberRepository;
import com.merchant.domain.valueobject.MerchantRole;
import lombok.RequiredArgsConstructor;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@RequiredArgsConstructor
public class InviteMerchantMemberService implements InviteMerchantMemberUseCase {
    private static final Duration DEFAULT_INVITATION_TTL = Duration.ofDays(7);

    private final MerchantAccountRepository merchants;
    private final MerchantMemberRepository members;
    private final IdGenerator ids;
    private final MerchantUserDirectoryPort userDirectory;
    private final MerchantRoleDirectoryPort roleDirectory;
    private final IdentityAccessInvitationPort invitationPort;

    @Override
    public MerchantMemberResult execute(InviteMerchantMemberCommand command) {
        Id merchantId = command.merchantId();
        MerchantAccount merchant = merchants.findById(merchantId)
                .orElseThrow(() -> notFound(merchantId));

        if (!merchant.isOperational()) {
            throw new MerchantDomainException(
                    new MerchantDomainError.MerchantNotOperational(
                            merchantId.getValue(),
                            merchant.getStatus().name()
                    ),
                    "Cannot invite members to non-operational merchant"
            );
        }

        merchant.requireSupportsTeamManagement();

        MerchantAccessScope resolvedScope = MerchantAccessScope.require(command.scopeKey(), command.scopeId());
        MerchantRole requestedRole = command.role();
        MerchantRole resolvedRole = resolveRole(requestedRole, resolvedScope);
        Set<String> actorRoles = requireCanInvite(merchant, command.actorId(), resolvedRole, command.actorRoleCodes());

        Instant now = Instant.now();
        Instant expiresAt = resolveExpiresAt(command.expiresAt(), now);

        ResolvedTarget target = resolveTarget(command);
        Id targetUserId = target.userId();
        if (targetUserId != null) {
            ensureNotActiveMember(merchantId, targetUserId);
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

        String roleCode = MerchantAdminAccessProfile.toRoleCode(resolvedRole.name());
        CreateInvitationRequest invitationRequest = new CreateInvitationRequest(
                targetEmail,
                roleCode,
                resolvedScope.scopeKey(),
                resolvedScope.scopeId(),
                expiresAt,
                command.actorId().getValue(),
                resolvedScope.scopeKey(),
                resolvedScope.scopeId(),
                actorRoles
        );
        InvitationEntry created = requiredInvitationPort.createInvitation(invitationRequest);
        Instant createdAt = created.createdAt() != null ? created.createdAt() : now;
        String resolvedUserId = targetUserId == null ? null : targetUserId.getValue();
        return new MerchantMemberResult(
                created.invitationId(),
                merchantId.getValue(),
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

    private void ensureNotActiveMember(Id merchantId, Id targetUserId) {
        Optional<MerchantMember> existingOptional = members.findByMerchantIdAndUserId(merchantId, targetUserId);
        if (existingOptional.isPresent() && existingOptional.get().isActive()) {
            throw new MerchantDomainException(
                    new MerchantDomainError.DuplicateMerchantMember(
                            merchantId.getValue(),
                            targetUserId.getValue()
                    ),
                    "User is already a member of this merchant"
            );
        }
    }

    private Instant resolveExpiresAt(Instant suppliedExpiresAt, Instant now) {
        if (suppliedExpiresAt == null) {
            return now.plus(DEFAULT_INVITATION_TTL);
        }
        if (!suppliedExpiresAt.isAfter(now)) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvalidField("invitationExpiresAt"),
                    "Invitation expiration must be in the future"
            );
        }
        return suppliedExpiresAt;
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

    private MerchantRole resolveRole(MerchantRole requestedRole, MerchantAccessScope scope) {
        if (requestedRole == null) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvalidField("role"),
                    "Role is required"
            );
        }
        if (requestedRole.isAdmin()) {
            return MerchantRole.merchantAdmin();
        }
        if (roleDirectory == null) {
            return requestedRole;
        }
        String roleCode = requestedRole.name().trim().toUpperCase(Locale.ROOT);
        RoleDirectoryEntry found = roleDirectory.findRolesByScope(scope.scopeKey(), scope.scopeId()).stream()
                .filter(entry -> entry.roleCode() != null && entry.roleCode().trim().equalsIgnoreCase(roleCode))
                .filter(entry -> MerchantRoleVisibilityPolicy.isAssignableInScope(
                        entry.roleCode(),
                        entry.kind(),
                        entry.active(),
                        entry.assignable(),
                        entry.scopeKey(),
                        entry.scopeId(),
                        scope.scopeKey(),
                        scope.scopeId()
                ))
                .findFirst()
                .orElseThrow(() -> new MerchantServiceException(
                        new MerchantServiceError.MerchantRoleNotFound(roleCode),
                        "Assignable merchant role not found: " + roleCode
                ));
        return MerchantRole.of(found.roleCode());
    }

    private Set<String> requireCanInvite(
            MerchantAccount merchant,
            Id actorId,
            MerchantRole targetRole,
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
                .orElseThrow(() -> unauthorized(actorId, "INVITE_MEMBER"));

        if (!actorMember.getRole().canManage(targetRole)) {
            throw unauthorized(actorId, "INVITE_ROLE_" + targetRole.name());
        }
        if (suppliedActorRoles != null && !suppliedActorRoles.isEmpty()) {
            return suppliedActorRoles;
        }
        return Set.of(MerchantAdminAccessProfile.toRoleCode(actorMember.getRole().name()));
    }

    private MerchantServiceException notFound(Id merchantId) {
        return new MerchantServiceException(
                new MerchantServiceError.MerchantNotFound(merchantId.getValue()),
                "Merchant account not found"
        );
    }

    private MerchantServiceException userNotFoundByEmail(String email) {
        return new MerchantServiceException(
                new MerchantServiceError.UserNotFoundByEmail(email),
                "No registered user found with email: " + email
        );
    }

    private MerchantServiceException unauthorized(Id actorId, String operation) {
        return new MerchantServiceException(
                new MerchantServiceError.UnauthorizedMemberOperation(actorId.getValue(), operation),
                "Actor is not authorized for operation: " + operation
        );
    }

    private record ResolvedTarget(Id userId, String email) {
    }
}
