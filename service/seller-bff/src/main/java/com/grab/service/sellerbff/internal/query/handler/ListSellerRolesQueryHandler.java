package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.ListRolesQuery;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.RolePageOutboundResult;
import org.springframework.stereotype.Component;

@Component
public class ListSellerRolesQueryHandler implements QueryHandler<ListRolesQuery, RolePageOutboundResult> {

    private final SellerMerchantOutboundPort outboundPort;

    public ListSellerRolesQueryHandler(SellerMerchantOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public RolePageOutboundResult handle(ListRolesQuery query) {
        return outboundPort.listRoles(
                query.merchantId(), query.name(), query.page(), query.size(), query.scopeKey(), query.scopeId()
        );
    }

    @Override
    public Class<ListRolesQuery> getQueryType() {
        return ListRolesQuery.class;
    }
}
