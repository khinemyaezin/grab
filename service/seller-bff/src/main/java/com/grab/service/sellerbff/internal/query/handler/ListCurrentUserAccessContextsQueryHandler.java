package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.AccessContextResponse;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.ListCurrentUserAccessContextsQuery;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ListCurrentUserAccessContextsQueryHandler
        implements QueryHandler<ListCurrentUserAccessContextsQuery, List<AccessContextResponse>> {

    private final SellerIdentityAdminOutboundPort outboundPort;

    public ListCurrentUserAccessContextsQueryHandler(SellerIdentityAdminOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public List<AccessContextResponse> handle(ListCurrentUserAccessContextsQuery query) {
        return outboundPort.listCurrentUserContexts();
    }

    @Override
    public Class<ListCurrentUserAccessContextsQuery> getQueryType() {
        return ListCurrentUserAccessContextsQuery.class;
    }
}
