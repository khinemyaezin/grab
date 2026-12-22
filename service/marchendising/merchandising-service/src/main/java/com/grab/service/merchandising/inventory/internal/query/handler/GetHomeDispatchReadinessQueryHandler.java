package com.grab.service.merchandising.inventory.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.merchandising.inventory.internal.config.InventoryReadTransactional;
import com.inventory.application.model.read.GetHomeDispatchReadinessQuery;
import com.inventory.application.model.read.HomeDispatchReadinessResult;
import com.inventory.application.port.inbound.GetHomeDispatchReadinessUseCase;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class GetHomeDispatchReadinessQueryHandler
        implements QueryHandler<GetHomeDispatchReadinessQuery, Optional<HomeDispatchReadinessResult>> {

    private final GetHomeDispatchReadinessUseCase useCase;

    public GetHomeDispatchReadinessQueryHandler(GetHomeDispatchReadinessUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    @InventoryReadTransactional
    public Optional<HomeDispatchReadinessResult> handle(GetHomeDispatchReadinessQuery query) {
        return useCase.execute(query);
    }

    @Override
    public Class<GetHomeDispatchReadinessQuery> getQueryType() {
        return GetHomeDispatchReadinessQuery.class;
    }
}
