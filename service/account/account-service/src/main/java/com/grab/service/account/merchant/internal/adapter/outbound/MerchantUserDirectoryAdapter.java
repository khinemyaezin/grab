package com.grab.service.account.merchant.internal.adapter.outbound;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.identity.application.model.read.FindUserByEmailQuery;
import com.identity.application.model.read.FindUsersByIdsQuery;
import com.identity.application.model.read.IdentityUserSummary;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Component
public class MerchantUserDirectoryAdapter implements MerchantUserDirectoryPort {

    private final QueryBus queryBus;

    public MerchantUserDirectoryAdapter(@Qualifier("accountQueryBus") QueryBus queryBus) {
        this.queryBus = queryBus;
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public Optional<UserDirectoryEntry> findByEmail(String email) {
        FindUserByEmailQuery query = new FindUserByEmailQuery(email);
        Optional<IdentityUserSummary> result = queryBus.dispatch(query);
        return result.map(summary -> new UserDirectoryEntry(summary.userId(), summary.email()));
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public Map<String, UserDirectoryEntry> findByUserIds(Set<String> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        FindUsersByIdsQuery query = new FindUsersByIdsQuery(userIds);
        Map<String, IdentityUserSummary> found = queryBus.dispatch(query);
        Map<String, UserDirectoryEntry> mapped = new HashMap<>();
        for (Map.Entry<String, IdentityUserSummary> entry : found.entrySet()) {
            IdentityUserSummary summary = entry.getValue();
            mapped.put(entry.getKey(), new UserDirectoryEntry(summary.userId(), summary.email()));
        }
        return Map.copyOf(mapped);
    }
}
