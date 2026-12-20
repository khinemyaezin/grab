package com.grab.service.merchandising.catalog.internal.query.handler;

import com.catalog.application.model.read.AssertProductPublishableQuery;
import com.catalog.application.port.inbound.AssertProductPublishableUseCase;
import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.merchandising.catalog.internal.config.CatalogReadTransactional;
import org.springframework.stereotype.Component;

@Component
public class AssertProductPublishableQueryHandler
        implements QueryHandler<AssertProductPublishableQuery, Void> {

    private final AssertProductPublishableUseCase assertProductPublishableUseCase;

    public AssertProductPublishableQueryHandler(AssertProductPublishableUseCase assertProductPublishableUseCase) {
        this.assertProductPublishableUseCase = assertProductPublishableUseCase;
    }

    @Override
    @CatalogReadTransactional
    public Void handle(AssertProductPublishableQuery query) {
        assertProductPublishableUseCase.execute(query);
        return null;
    }

    @Override
    public Class<AssertProductPublishableQuery> getQueryType() {
        return AssertProductPublishableQuery.class;
    }
}
