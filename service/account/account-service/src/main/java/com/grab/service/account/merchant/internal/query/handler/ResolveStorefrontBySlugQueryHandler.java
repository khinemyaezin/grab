package com.grab.service.account.merchant.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.account.merchant.internal.config.MerchantReadTransactional;
import com.merchant.application.model.read.PublicStorefrontView;
import com.merchant.application.model.read.ResolveStorefrontBySlugQuery;
import com.merchant.application.port.inbound.ResolveStorefrontBySlugUseCase;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class ResolveStorefrontBySlugQueryHandler
        implements QueryHandler<ResolveStorefrontBySlugQuery, Optional<PublicStorefrontView>> {

    private final ResolveStorefrontBySlugUseCase useCase;

    public ResolveStorefrontBySlugQueryHandler(ResolveStorefrontBySlugUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    @MerchantReadTransactional
    public Optional<PublicStorefrontView> handle(ResolveStorefrontBySlugQuery query) {
        return useCase.execute(query);
    }

    @Override
    public Class<ResolveStorefrontBySlugQuery> getQueryType() {
        return ResolveStorefrontBySlugQuery.class;
    }
}
