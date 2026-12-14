package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.ListAccessAssignmentsForUserQuery;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.AccessAssignmentOutboundResult;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ListAccessAssignmentsForUserQueryHandler
        implements QueryHandler<ListAccessAssignmentsForUserQuery, List<AccessAssignmentOutboundResult>> {

    private final SellerIdentityAdminOutboundPort outboundPort;

    public ListAccessAssignmentsForUserQueryHandler(SellerIdentityAdminOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public List<AccessAssignmentOutboundResult> handle(ListAccessAssignmentsForUserQuery query) {
        return outboundPort.listAssignmentsForUser(query.userId(), query.actorScopeKey(), query.actorScopeId());
    }

    @Override
    public Class<ListAccessAssignmentsForUserQuery> getQueryType() {
        return ListAccessAssignmentsForUserQuery.class;
    }
}
