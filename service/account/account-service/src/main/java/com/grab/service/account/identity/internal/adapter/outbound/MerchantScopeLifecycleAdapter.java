package com.grab.service.account.identity.internal.adapter.outbound;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.id.Id;
import com.grab.service.account.identity.internal.config.IdentityTransactional;
import com.identity.application.port.outbound.SellerScopeLifecyclePort;
import com.merchant.application.model.read.MerchantScopeRevision;
import com.merchant.application.model.read.ResolveMerchantScopeRevisionQuery;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

import java.util.Optional;

@Component
public class MerchantScopeLifecycleAdapter implements SellerScopeLifecyclePort {

    private final QueryBus queryBus;

    public MerchantScopeLifecycleAdapter(@Qualifier("accountQueryBus") QueryBus queryBus) {
        this.queryBus = queryBus;
    }

    @Override
    @IdentityTransactional(propagation = Propagation.NOT_SUPPORTED)
    public Optional<ScopeRevision> find(String key, Id id) {
        if (!"merchant.account".equals(key) && !"merchant.storefront".equals(key)) {
            return Optional.of(new ScopeRevision(0, 0));
        }
        MerchantScopeRevision result = queryBus.dispatch(new ResolveMerchantScopeRevisionQuery(key, id));
        return Optional.ofNullable(result)
                .map(value -> new ScopeRevision(value.merchantRevision(), value.storefrontRevision()));
    }
}
