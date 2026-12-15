package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.InviteMerchantMemberCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.port.inbound.InviteMerchantMemberUseCase;
import com.merchant.application.port.outbound.MerchantRoleDirectoryPort;
import com.merchant.application.port.outbound.MerchantRoleDirectoryPort.RoleDirectoryEntry;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort.UserDirectoryEntry;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.MerchantMember;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.MerchantMemberRepository;
import com.merchant.domain.valueobject.MerchantRole;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@RequiredArgsConstructor
public class InviteMerchantMemberService implements InviteMerchantMemberUseCase {
    private final MerchantAccountRepository merchants;
    private final MerchantMemberRepository members;
    private final IdGenerator ids;
    private final MerchantUserDirectoryPort userDirectory;
    private final MerchantRoleDirectoryPort roleDirectory;

    public InviteMerchantMemberService(
            MerchantAccountRepository merchants,
            MerchantMemberRepository members,
            IdGenerator ids
    ) {
        this(merchants, members, ids, null, null);
    }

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

        MerchantRole requestedRole = command.role();
        MerchantRole resolvedRole = resolveRole(requestedRole);
        requireCanInvite(merchant, command.actorId(), resolvedRole);

        ResolvedTarget target = resolveTarget(command);
        Id targetUserId = target.userId();

        Instant now = Instant.now();
        Optional<MerchantMember> existingOptional = members.findByMerchantIdAndUserId(merchantId, targetUserId);
        if (existingOptional.isPresent()) {
            MerchantMember existingMember = existingOptional.get();
            if (!existingMember.isRemoved()) {
                throw new MerchantDomainException(
                        new MerchantDomainError.DuplicateMerchantMember(
                                merchantId.getValue(),
                                targetUserId.getValue()
                        ),
                        "User is already a member of this merchant"
                );
            }
            existingMember.reinvite(resolvedRole, command.actorId(), command.expiresAt(), now);
            MerchantMember reinvited = members.save(existingMember);
            return MerchantMemberResult.from(reinvited, target.email());
        }

        if (members.existsActiveOrInvitedByMerchantIdAndUserId(merchantId, targetUserId)) {
            throw new MerchantDomainException(
                    new MerchantDomainError.DuplicateMerchantMember(
                            merchantId.getValue(),
                            targetUserId.getValue()
                    ),
                    "User is already a member of this merchant"
            );
        }

        Id newMemberId = ids.generateId();
        MerchantMember member = MerchantMember.invite(
                newMemberId,
                merchantId,
                targetUserId,
                resolvedRole,
                command.actorId(),
                command.expiresAt(),
                now
        );

        MerchantMember saved = members.save(member);
        return MerchantMemberResult.from(saved, target.email());
    }

    private ResolvedTarget resolveTarget(InviteMerchantMemberCommand command) {
        Id suppliedUserId = command.targetUserId();
        String suppliedEmail = command.targetEmail();
        if (suppliedEmail != null && !suppliedEmail.isBlank()) {
            String normalizedEmail = suppliedEmail.trim().toLowerCase(Locale.ROOT);
            if (userDirectory == null) {
                if (suppliedUserId == null) {
                    throw userNotFoundByEmail(normalizedEmail);
                }
                return new ResolvedTarget(suppliedUserId, normalizedEmail);
            }
            UserDirectoryEntry entry = userDirectory.findByEmail(normalizedEmail)
                    .orElseThrow(() -> userNotFoundByEmail(normalizedEmail));
            Id resolvedId = ids.convertIdFrom(entry.userId());
            return new ResolvedTarget(resolvedId, entry.email());
        }
        if (suppliedUserId == null) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvalidField("email"),
                    "Target email or user ID is required"
            );
        }
        String resolvedEmail = resolveEmailForUserId(suppliedUserId.getValue());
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

    private MerchantRole resolveRole(MerchantRole requestedRole) {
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
        RoleDirectoryEntry found = roleDirectory.findAssignableRole(roleCode)
                .orElseThrow(() -> new MerchantServiceException(
                        new MerchantServiceError.MerchantRoleNotFound(roleCode),
                        "Assignable merchant role not found: " + roleCode
                ));
        return MerchantRole.of(found.roleCode(), found.authorityCodes());
    }

    private void requireCanInvite(MerchantAccount merchant, Id actorId, MerchantRole targetRole) {
        if (merchant.isApplicant(actorId)) {
            return;
        }

        MerchantMember actorMember = members.findByMerchantIdAndUserId(merchant.getId(), actorId)
                .filter(m -> m.getStatus().isActive())
                .orElseThrow(() -> unauthorized(actorId, "INVITE_MEMBER"));

        if (!actorMember.getRole().canManage(targetRole)) {
            throw unauthorized(actorId, "INVITE_ROLE_" + targetRole.name());
        }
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
