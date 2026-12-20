package com.grab.service.merchandising.catalog.internal.query.handler;

import com.catalog.application.model.read.AssertProductUpdatableQuery;
import com.catalog.application.model.read.AssertProductUpdatableResult;
import com.catalog.application.port.inbound.AssertProductUpdatableUseCase;
import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.merchandising.catalog.internal.config.CatalogReadTransactional;
import org.springframework.stereotype.Component;

@Component
public class AssertProductUpdatableQueryHandler
        implements QueryHandler<AssertProductUpdatableQuery, AssertProductUpdatableResult> {

    private final AssertProductUpdatableUseCase assertProductUpdatableUseCase;

    public AssertProductUpdatableQueryHandler(AssertProductUpdatableUseCase assertProductUpdatableUseCase) {
        this.assertProductUpdatableUseCase = assertProductUpdatableUseCase;
    }

    @Override
    @CatalogReadTransactional
    public AssertProductUpdatableResult handle(AssertProductUpdatableQuery query) {
        return assertProductUpdatableUseCase.execute(query);
    }

    @Override
    public Class<AssertProductUpdatableQuery> getQueryType() {
        return AssertProductUpdatableQuery.class;
    }
}
