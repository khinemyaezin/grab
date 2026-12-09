package com.grab.service.merchandising.catalog.internal.query.handler;

import com.catalog.application.model.read.AssertVariantUpdatableQuery;
import com.catalog.application.model.read.AssertVariantUpdatableResult;
import com.catalog.application.port.inbound.AssertVariantUpdatableUseCase;
import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.merchandising.catalog.internal.config.CatalogReadTransactional;
import org.springframework.stereotype.Component;

@Component
public class AssertVariantUpdatableQueryHandler
        implements QueryHandler<AssertVariantUpdatableQuery, AssertVariantUpdatableResult> {

    private final AssertVariantUpdatableUseCase assertVariantUpdatableUseCase;

    public AssertVariantUpdatableQueryHandler(AssertVariantUpdatableUseCase assertVariantUpdatableUseCase) {
        this.assertVariantUpdatableUseCase = assertVariantUpdatableUseCase;
    }

    @Override
    @CatalogReadTransactional
    public AssertVariantUpdatableResult handle(AssertVariantUpdatableQuery query) {
        return assertVariantUpdatableUseCase.execute(query);
    }

    @Override
    public Class<AssertVariantUpdatableQuery> getQueryType() {
        return AssertVariantUpdatableQuery.class;
    }
}
