package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.AccessContextResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.ListCurrentUserAccessContextsQuery;
import com.grab.framework.cqrs.query.QueryBus;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SellerAccessContextQueryService {

    private final QueryBus queryBus;

    public SellerAccessContextQueryService(@Qualifier("sellerQueryBus") QueryBus queryBus) {
        this.queryBus = queryBus;
    }

    public List<AccessContextResponse> listContexts(SellerSecurityPrincipal principal) {
        if (principal == null) {
            return List.of();
        }
        ListCurrentUserAccessContextsQuery query = new ListCurrentUserAccessContextsQuery();
        return queryBus.dispatch(query);
    }
}

