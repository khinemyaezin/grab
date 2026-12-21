package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.ChangeMerchantMemberRoleCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.port.inbound.ChangeMerchantMemberRoleUseCase;
import com.merchant.application.port.outbound.MerchantRoleDirectoryPort;
import com.merchant.application.port.outbound.MerchantRoleDirectoryPort.RoleDirectoryEntry;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort.UserDirectoryEntry;
import com.merchant.application.security.MerchantAdminAccessProfile;
import com.merchant.application.security.MerchantScopeManifest;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.MerchantMember;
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
import java.util.Optional;
import java.util.Set;

@RequiredArgsConstructor
public class ChangeMerchantMemberRoleService implements ChangeMerchantMemberRoleUseCase {
    private static final String CUSTOM_KIND = "CUSTOM";
    private static final String SYSTEM_KIND = "SYSTEM";

    private final MerchantAccountRepository merchants;
    private final MerchantMemberRepository members;
    private final MerchantTeamGovernanceService teamGovernance;
    private final MerchantRoleDirectoryPort roleDirectory;
    private final MerchantUserDirectoryPort userDirectory;

    @Override
    public MerchantMemberResult execute(ChangeMerchantMemberRoleCommand command) {
        Id merchantId = command.merchantId();
        MerchantAccount merchant = merchants.findByIdForUpdate(merchantId)
                .orElseThrow(() -> notFound(merchantId));
        merchant.requireReadyForTeamManagement();

        Id memberId = command.memberId();
        MerchantMember member = members.findById(memberId)
                .orElseThrow(() -> memberNotFound(memberId));
        member.requireBelongsTo(merchantId);

        Optional<MerchantMember> actorMember = members.findByMerchantIdAndUserId(merchantId, command.actorId());
        teamGovernance.authorizeRoleChange(merchant, command.actorId(), actorMember, member);

        MerchantRole resolvedRole = resolveRole(command.newRole(), merchantId);
        long activeAdminCount = members.countActiveAdmins(merchantId);
        member.changeRole(resolvedRole, activeAdminCount, Instant.now());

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
                .filter(entry -> isAssignableInMerchantScope(entry, scopeKey, scopeId))
                .findFirst()
                .orElseThrow(() -> new MerchantServiceException(
                        new MerchantServiceError.MerchantRoleNotFound(roleCode),
                        "Assignable merchant role not found: " + roleCode
                ));
        return MerchantRole.of(found.roleCode());
    }

    private static boolean isAssignableInMerchantScope(RoleDirectoryEntry entry, String scopeKey, String scopeId) {
        if (!entry.active() || !entry.assignable() || entry.kind() == null) {
            return false;
        }
        if (CUSTOM_KIND.equalsIgnoreCase(entry.kind())) {
            return scopeKey.equalsIgnoreCase(entry.scopeKey()) && scopeId.equals(entry.scopeId());
        }
        if (SYSTEM_KIND.equalsIgnoreCase(entry.kind())) {
            boolean unscoped = entry.scopeKey() == null || entry.scopeKey().isBlank();
            return unscoped && MerchantAdminAccessProfile.ADMIN_ROLE_CODE.equalsIgnoreCase(entry.roleCode());
        }
        return false;
    }

    private String resolveEmail(String userId) {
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

    private static MerchantServiceException memberNotFound(Id memberId) {
        return new MerchantServiceException(
                new MerchantServiceError.MemberNotFound(memberId.getValue()),
                "Merchant member not found"
        );
    }
}
