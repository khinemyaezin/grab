package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.ListAssignableMerchantAuthoritiesQuery;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.AuthorityOptionOutboundResult;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ListAssignableMerchantAuthoritiesQueryHandler
        implements QueryHandler<ListAssignableMerchantAuthoritiesQuery, List<AuthorityOptionOutboundResult>> {

    private final SellerIdentityAdminOutboundPort outboundPort;

    public ListAssignableMerchantAuthoritiesQueryHandler(SellerIdentityAdminOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public List<AuthorityOptionOutboundResult> handle(ListAssignableMerchantAuthoritiesQuery query) {
        return outboundPort.listAssignableMerchantAuthorities();
    }

    @Override
    public Class<ListAssignableMerchantAuthoritiesQuery> getQueryType() {
        return ListAssignableMerchantAuthoritiesQuery.class;
    }
}
