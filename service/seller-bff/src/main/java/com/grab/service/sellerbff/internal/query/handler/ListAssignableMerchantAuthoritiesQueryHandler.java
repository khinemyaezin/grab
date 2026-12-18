package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.ListAssignableMerchantAuthoritiesQuery;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.AuthorityOptionOutboundResult;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ListAssignableMerchantAuthoritiesQueryHandler
        implements QueryHandler<ListAssignableMerchantAuthoritiesQuery, List<AuthorityOptionOutboundResult>> {

    private final SellerMerchantOutboundPort outboundPort;

    public ListAssignableMerchantAuthoritiesQueryHandler(SellerMerchantOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public List<AuthorityOptionOutboundResult> handle(ListAssignableMerchantAuthoritiesQuery query) {
        return outboundPort.listAssignableMerchantAuthorities(query.merchantId());
    }

    @Override
    public Class<ListAssignableMerchantAuthoritiesQuery> getQueryType() {
        return ListAssignableMerchantAuthoritiesQuery.class;
    }
}
