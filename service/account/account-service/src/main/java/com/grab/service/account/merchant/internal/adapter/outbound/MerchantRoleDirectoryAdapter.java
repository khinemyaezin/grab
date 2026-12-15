package com.grab.service.account.merchant.internal.adapter.outbound;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.identity.application.model.read.FindAssignableRoleQuery;
import com.identity.application.model.write.RoleResult;
import com.merchant.application.port.outbound.MerchantRoleDirectoryPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

import java.util.Optional;

@Component
public class MerchantRoleDirectoryAdapter implements MerchantRoleDirectoryPort {

    private final QueryBus queryBus;

    public MerchantRoleDirectoryAdapter(@Qualifier("accountQueryBus") QueryBus queryBus) {
        this.queryBus = queryBus;
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public Optional<RoleDirectoryEntry> findAssignableRole(String roleCode) {
        FindAssignableRoleQuery query = new FindAssignableRoleQuery(roleCode);
        Optional<RoleResult> result = queryBus.dispatch(query);
        return result.map(role -> new RoleDirectoryEntry(role.code(), role.authorities()));
    }
}
