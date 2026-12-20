package com.grab.service.account.merchant.internal.adapter.outbound;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.identity.application.model.read.ListRolesByScopeQuery;
import com.identity.application.model.read.ListRolesResult;
import com.merchant.application.port.outbound.MerchantRoleDirectoryPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

import java.util.List;

@Component
public class MerchantRoleDirectoryAdapter implements MerchantRoleDirectoryPort {

    private final QueryBus queryBus;

    public MerchantRoleDirectoryAdapter(@Qualifier("accountQueryBus") QueryBus queryBus) {
        this.queryBus = queryBus;
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public List<RoleDirectoryEntry> findRolesByScope(String scopeKey, String scopeId) {
        ListRolesByScopeQuery query = new ListRolesByScopeQuery(scopeKey, scopeId);
        List<ListRolesResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            return List.of();
        }
        return results.stream()
                .map(role -> new RoleDirectoryEntry(
                        role.code(),
                        role.kind(),
                        role.active(),
                        role.assignable(),
                        role.scopeKey(),
                        role.scopeId()
                ))
                .toList();
    }
}
