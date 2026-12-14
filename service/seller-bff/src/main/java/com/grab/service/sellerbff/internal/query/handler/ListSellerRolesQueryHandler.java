package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.ListRolesQuery;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.RoleOutboundResult;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ListSellerRolesQueryHandler implements QueryHandler<ListRolesQuery, List<RoleOutboundResult>> {

    private final SellerIdentityAdminOutboundPort outboundPort;

    public ListSellerRolesQueryHandler(SellerIdentityAdminOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public List<RoleOutboundResult> handle(ListRolesQuery query) {
        return outboundPort.listRoles(query.name(), query.page(), query.size());
    }

    @Override
    public Class<ListRolesQuery> getQueryType() {
        return ListRolesQuery.class;
    }
}
