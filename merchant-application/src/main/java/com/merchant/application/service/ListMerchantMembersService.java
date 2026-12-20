package com.merchant.application.service;

import com.merchant.application.model.read.ListMerchantMembersQuery;
import com.merchant.application.model.read.MerchantMemberView;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.port.inbound.ListMerchantMembersUseCase;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort;
import com.merchant.application.port.outbound.IdentityAccessInvitationPort.InvitationEntry;
import com.merchant.application.port.outbound.MerchantMemberQueryPort;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort.UserDirectoryEntry;
import com.merchant.application.security.MerchantScopeManifest;
import com.merchant.domain.enums.AccessProvisioningStatus;
import com.merchant.domain.enums.MemberStatus;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class ListMerchantMembersService implements ListMerchantMembersUseCase {
    private final MerchantMemberQueryPort queryPort;
    private final MerchantUserDirectoryPort userDirectory;
    private final IdentityAccessInvitationPort invitationPort;

    @Override
    public List<MerchantMemberResult> execute(ListMerchantMembersQuery query) {
        String merchantId = query.merchantId().getValue();
        List<MerchantMemberView> views = queryPort.findByMerchantId(merchantId);
        Map<String, UserDirectoryEntry> directoryEntries = resolveUserEmails(views);
        List<MerchantMemberResult> results = new ArrayList<>();
        for (MerchantMemberView view : views) {
            UserDirectoryEntry entry = directoryEntries.get(view.userId());
            String email = entry != null ? entry.email() : view.email();
            results.add(MerchantMemberResult.from(view, email));
        }
        if (invitationPort != null) {
            Set<String> activeEmails = results.stream()
                    .filter(member -> MemberStatus.ACTIVE.name().equalsIgnoreCase(member.status()))
                    .map(MerchantMemberResult::email)
                    .filter(email -> email != null && !email.isBlank())
                    .map(email -> email.trim().toLowerCase(Locale.ROOT))
                    .collect(Collectors.toSet());
            List<InvitationEntry> pendingInvitations = invitationPort.listPendingByScope(
                    MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                    merchantId
            );
            for (InvitationEntry invitation : pendingInvitations) {
                String normalizedEmail = invitation.inviteeEmail() == null
                        ? null
                        : invitation.inviteeEmail().trim().toLowerCase(Locale.ROOT);
                if (normalizedEmail != null && activeEmails.contains(normalizedEmail)) {
                    continue;
                }
                String resolvedUserId = resolveUserIdByEmail(normalizedEmail);
                Instant createdAt = invitation.createdAt();
                results.add(new MerchantMemberResult(
                        invitation.invitationId(),
                        merchantId,
                        resolvedUserId,
                        invitation.inviteeEmail(),
                        invitation.roleCode(),
                        MemberStatus.INVITED.name(),
                        invitation.invitedBy(),
                        invitation.expiresAt(),
                        null,
                        createdAt,
                        createdAt,
                        0L,
                        AccessProvisioningStatus.PENDING.name(),
                        null
                ));
            }
        }
        return List.copyOf(results);
    }

    private String resolveUserIdByEmail(String normalizedEmail) {
        if (userDirectory == null || normalizedEmail == null || normalizedEmail.isBlank()) {
            return null;
        }
        return userDirectory.findByEmail(normalizedEmail)
                .map(UserDirectoryEntry::userId)
                .orElse(null);
    }

    private Map<String, UserDirectoryEntry> resolveUserEmails(List<MerchantMemberView> views) {
        if (userDirectory == null || views.isEmpty()) {
            return Map.of();
        }
        Set<String> userIds = views.stream()
                .map(MerchantMemberView::userId)
                .collect(Collectors.toSet());
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return userDirectory.findByUserIds(userIds);
    }
}
