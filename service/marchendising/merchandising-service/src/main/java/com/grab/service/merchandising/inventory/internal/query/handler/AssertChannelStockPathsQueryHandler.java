package com.grab.service.merchandising.inventory.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.merchandising.inventory.internal.config.InventoryReadTransactional;
import com.inventory.application.model.read.AssertChannelStockPathsQuery;
import com.inventory.application.port.inbound.AssertChannelStockPathsUseCase;
import org.springframework.stereotype.Component;

@Component
public class AssertChannelStockPathsQueryHandler
        implements QueryHandler<AssertChannelStockPathsQuery, Void> {

    private final AssertChannelStockPathsUseCase assertChannelStockPathsUseCase;

    public AssertChannelStockPathsQueryHandler(AssertChannelStockPathsUseCase assertChannelStockPathsUseCase) {
        this.assertChannelStockPathsUseCase = assertChannelStockPathsUseCase;
    }

    @Override
    @InventoryReadTransactional
    public Void handle(AssertChannelStockPathsQuery query) {
        assertChannelStockPathsUseCase.execute(query);
        return null;
    }

    @Override
    public Class<AssertChannelStockPathsQuery> getQueryType() {
        return AssertChannelStockPathsQuery.class;
    }
}
