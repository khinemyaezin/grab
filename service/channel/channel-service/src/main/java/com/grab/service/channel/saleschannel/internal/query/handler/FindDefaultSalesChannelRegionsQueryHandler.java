package com.grab.service.channel.saleschannel.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.framework.id.Id;
import com.grab.service.channel.saleschannel.internal.config.SalesChannelReadTransactional;
import com.saleschannel.application.model.read.FindDefaultSalesChannelRegionsQuery;
import com.saleschannel.application.port.inbound.FindDefaultSalesChannelRegionsUseCase;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class FindDefaultSalesChannelRegionsQueryHandler
        implements QueryHandler<FindDefaultSalesChannelRegionsQuery, Map<Id, Id>> {

    private final FindDefaultSalesChannelRegionsUseCase useCase;

    public FindDefaultSalesChannelRegionsQueryHandler(FindDefaultSalesChannelRegionsUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    @SalesChannelReadTransactional
    public Map<Id, Id> handle(FindDefaultSalesChannelRegionsQuery query) {
        return useCase.execute(query.salesChannelIds());
    }

    @Override
    public Class<FindDefaultSalesChannelRegionsQuery> getQueryType() {
        return FindDefaultSalesChannelRegionsQuery.class;
    }
}
