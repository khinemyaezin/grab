package com.merchant.application.service;

import com.merchant.application.model.read.ListMyPendingInvitationsQuery;
import com.merchant.application.model.read.MerchantAccountView;
import com.merchant.application.model.write.MerchantInvitationResult;
import com.merchant.application.port.inbound.ListMyPendingInvitationsUseCase;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort.InvitationEntry;
import com.merchant.application.port.outbound.MerchantAccountQueryPort;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort.UserDirectoryEntry;
import com.merchant.application.security.MerchantScopeManifest;
import com.merchant.domain.enums.MemberStatus;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class ListMyPendingInvitationsService implements ListMyPendingInvitationsUseCase {
    private final MerchantAccountQueryPort merchantAccountQueryPort;
    private final MerchantUserDirectoryPort userDirectory;
    private final IdentityAccessInvitationPort invitationPort;

    @Override
    public List<MerchantInvitationResult> execute(ListMyPendingInvitationsQuery query) {
        String userId = query.userId().getValue();
        String email = resolveEmail(query.userEmail(), userId);
        if (email == null || email.isBlank()) {
            return List.of();
        }
        List<InvitationEntry> pending = invitationPort.listPendingByInviteeEmail(
                email,
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY
        );
        if (pending.isEmpty()) {
            return List.of();
        }
        Map<String, MerchantAccountView> merchantsById = loadMerchants(pending);
        return pending.stream()
                .map(entry -> toResult(entry, userId, merchantsById.get(entry.scopeId())))
                .toList();
    }

    private String resolveEmail(String suppliedEmail, String userId) {
        if (suppliedEmail != null && !suppliedEmail.isBlank()) {
            return suppliedEmail.trim();
        }
        if (userDirectory == null || userId == null || userId.isBlank()) {
            return null;
        }
        Map<String, UserDirectoryEntry> entries = userDirectory.findByUserIds(Set.of(userId));
        UserDirectoryEntry entry = entries.get(userId);
        return entry == null ? null : entry.email();
    }

    private Map<String, MerchantAccountView> loadMerchants(List<InvitationEntry> entries) {
        if (merchantAccountQueryPort == null) {
            return Map.of();
        }
        Set<String> merchantIds = entries.stream()
                .map(InvitationEntry::scopeId)
                .filter(id -> id != null && !id.isBlank())
                .collect(Collectors.toSet());
        if (merchantIds.isEmpty()) {
            return Map.of();
        }
        List<MerchantAccountView> views = merchantAccountQueryPort.findByIds(merchantIds);
        return views.stream()
                .collect(Collectors.toMap(
                        MerchantAccountView::merchantId,
                        Function.identity(),
                        (first, ignored) -> first
                ));
    }

    private MerchantInvitationResult toResult(
            InvitationEntry entry,
            String userId,
            MerchantAccountView merchant
    ) {
        String displayName = merchant == null ? null : merchant.displayName();
        String merchantType = merchant == null || merchant.type() == null ? null : merchant.type().name();
        return new MerchantInvitationResult(
                entry.invitationId(),
                entry.scopeId(),
                displayName,
                merchantType,
                userId,
                entry.roleCode(),
                MemberStatus.INVITED.name(),
                entry.invitedBy(),
                entry.expiresAt(),
                entry.createdAt()
        );
    }
}
