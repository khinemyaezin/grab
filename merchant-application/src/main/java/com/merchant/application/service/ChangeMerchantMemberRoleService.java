package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.ChangeMerchantMemberRoleCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.policy.MerchantRoleVisibilityPolicy;
import com.merchant.application.port.inbound.ChangeMerchantMemberRoleUseCase;
import com.merchant.application.port.outbound.MerchantRoleDirectoryPort;
import com.merchant.application.port.outbound.MerchantRoleDirectoryPort.RoleDirectoryEntry;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort.UserDirectoryEntry;
import com.merchant.application.security.MerchantScopeManifest;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.MerchantMember;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.policy.MerchantOwnershipPolicy;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.MerchantMemberRepository;
import com.merchant.domain.valueobject.MerchantRole;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@RequiredArgsConstructor
public class ChangeMerchantMemberRoleService implements ChangeMerchantMemberRoleUseCase {
    private final MerchantAccountRepository merchants;
    private final MerchantMemberRepository members;
    private final MerchantOwnershipPolicy ownershipPolicy;
    private final MerchantRoleDirectoryPort roleDirectory;
    private final MerchantUserDirectoryPort userDirectory;

    public ChangeMerchantMemberRoleService(
            MerchantAccountRepository merchants,
            MerchantMemberRepository members,
            MerchantOwnershipPolicy ownershipPolicy
    ) {
        this(merchants, members, ownershipPolicy, null, null);
    }

    @Override
    public MerchantMemberResult execute(ChangeMerchantMemberRoleCommand command) {
        Id merchantId = command.merchantId();
        MerchantAccount merchant = merchants.findById(merchantId)
                .orElseThrow(() -> notFound(merchantId));

        merchant.requireSupportsTeamManagement();

        requireAdmin(merchant, command.actorId());

        Id memberId = command.memberId();
        MerchantMember member = members.findById(memberId)
                .orElseThrow(() -> memberNotFound(memberId));

        if (!member.getMerchantId().equals(merchantId)) {
            throw new MerchantDomainException(
                    new MerchantDomainError.ApplicantAccessForbidden(merchantId.getValue()),
                    "Member does not belong to specified merchant"
            );
        }

        MerchantRole resolvedRole = resolveRole(command.newRole(), merchantId);

        if (member.isActive() && member.isAdmin() && !resolvedRole.isAdmin()) {
            long activeAdminCount = members.countActiveAdmins(merchantId);
            ownershipPolicy.requireNotSoleAdmin(member, activeAdminCount);
        }

        member.changeRole(resolvedRole, Instant.now());
        MerchantMember saved = members.save(member);
        String email = resolveEmail(saved.getUserId().getValue());
        return MerchantMemberResult.from(saved, email);
    }

    private MerchantRole resolveRole(MerchantRole requestedRole, Id merchantId) {
        if (requestedRole == null) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvalidField("newRole"),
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
        String scopeKey = MerchantScopeManifest.ACCOUNT_SCOPE_KEY;
        String scopeId = merchantId.getValue();
        RoleDirectoryEntry found = roleDirectory.findRolesByScope(scopeKey, scopeId).stream()
                .filter(entry -> entry.roleCode() != null && entry.roleCode().trim().equalsIgnoreCase(roleCode))
                .filter(entry -> MerchantRoleVisibilityPolicy.isAssignableInScope(
                        entry.roleCode(),
                        entry.kind(),
                        entry.active(),
                        entry.assignable(),
                        entry.scopeKey(),
                        entry.scopeId(),
                        scopeKey,
                        scopeId
                ))
                .findFirst()
                .orElseThrow(() -> new MerchantServiceException(
                        new MerchantServiceError.MerchantRoleNotFound(roleCode),
                        "Assignable merchant role not found: " + roleCode
                ));
        return MerchantRole.of(found.roleCode());
    }

    private String resolveEmail(String userId) {
        if (userDirectory == null || userId == null || userId.isBlank()) {
            return null;
        }
        Map<String, UserDirectoryEntry> entries = userDirectory.findByUserIds(Set.of(userId));
        UserDirectoryEntry entry = entries.get(userId);
        return entry == null ? null : entry.email();
    }

    private void requireAdmin(MerchantAccount merchant, Id actorId) {
        if (merchant.isApplicant(actorId)) {
            return;
        }

        MerchantMember actorMember = members.findByMerchantIdAndUserId(merchant.getId(), actorId)
                .filter(m -> m.getStatus().isActive())
                .orElseThrow(() -> unauthorized(actorId, "CHANGE_ROLE"));

        if (!actorMember.isAdmin()) {
            throw unauthorized(actorId, "CHANGE_ROLE");
        }
    }

    private MerchantServiceException notFound(Id merchantId) {
        return new MerchantServiceException(
                new MerchantServiceError.MerchantNotFound(merchantId.getValue()),
                "Merchant account not found"
        );
    }

    private MerchantServiceException memberNotFound(Id memberId) {
        return new MerchantServiceException(
                new MerchantServiceError.MemberNotFound(memberId.getValue()),
                "Merchant member not found"
        );
    }

    private MerchantServiceException unauthorized(Id actorId, String operation) {
        return new MerchantServiceException(
                new MerchantServiceError.UnauthorizedMemberOperation(actorId.getValue(), operation),
                "Actor is not authorized for operation: " + operation
        );
    }
}
