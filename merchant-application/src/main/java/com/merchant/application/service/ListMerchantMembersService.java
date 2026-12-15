package com.merchant.application.service;

import com.merchant.application.model.read.ListMerchantMembersQuery;
import com.merchant.application.model.read.MerchantMemberView;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.port.inbound.ListMerchantMembersUseCase;
import com.merchant.application.port.outbound.MerchantMemberQueryPort;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort.UserDirectoryEntry;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class ListMerchantMembersService implements ListMerchantMembersUseCase {
    private final MerchantMemberQueryPort queryPort;
    private final MerchantUserDirectoryPort userDirectory;

    public ListMerchantMembersService(MerchantMemberQueryPort queryPort) {
        this(queryPort, null);
    }

    @Override
    public List<MerchantMemberResult> execute(ListMerchantMembersQuery query) {
        List<MerchantMemberView> views = queryPort.findByMerchantId(query.merchantId().getValue());
        if (views.isEmpty()) {
            return List.of();
        }
        Map<String, UserDirectoryEntry> directoryEntries = resolveUserEmails(views);
        return views.stream()
                .map(view -> {
                    UserDirectoryEntry entry = directoryEntries.get(view.userId());
                    String email = entry != null ? entry.email() : view.email();
                    return MerchantMemberResult.from(view, email);
                })
                .toList();
    }

    private Map<String, UserDirectoryEntry> resolveUserEmails(List<MerchantMemberView> views) {
        if (userDirectory == null) {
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
