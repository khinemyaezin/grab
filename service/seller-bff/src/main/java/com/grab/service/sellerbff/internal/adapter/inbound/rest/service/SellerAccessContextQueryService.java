package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.AccessContextResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.SellerSessionIdentityMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.ListCurrentUserAccessContextsQuery;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.AccessContextOutboundResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
public class SellerAccessContextQueryService {

    private final QueryBus queryBus;
    private final SellerSessionIdentityMapper mapper;

    public SellerAccessContextQueryService(
            @Qualifier("sellerQueryBus") QueryBus queryBus,
            SellerSessionIdentityMapper mapper
    ) {
        this.queryBus = Objects.requireNonNull(queryBus, "queryBus is required");
        this.mapper = Objects.requireNonNull(mapper, "mapper is required");
    }

    public List<AccessContextResponse> listContexts(SellerSecurityPrincipal principal) {
        if (principal == null) {
            return List.of();
        }
        List<AccessContextOutboundResult> results = queryBus.dispatch(new ListCurrentUserAccessContextsQuery());
        return results == null ? List.of() : mapper.toAccessContextResponseList(results);
    }
}
