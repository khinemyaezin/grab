package com.grab.service.channel.saleschannel.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.channel.saleschannel.internal.config.SalesChannelReadTransactional;
import com.saleschannel.application.model.read.FindSalesChannelSliceQuery;
import com.saleschannel.application.model.read.FindSalesChannelSliceResult;
import com.saleschannel.application.port.inbound.FindSalesChannelSliceUseCase;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class FindSalesChannelSliceQueryHandler
        implements QueryHandler<FindSalesChannelSliceQuery, Optional<FindSalesChannelSliceResult>> {

    private final FindSalesChannelSliceUseCase findSalesChannelSliceUseCase;

    public FindSalesChannelSliceQueryHandler(FindSalesChannelSliceUseCase findSalesChannelSliceUseCase) {
        this.findSalesChannelSliceUseCase = findSalesChannelSliceUseCase;
    }

    @Override
    @SalesChannelReadTransactional
    public Optional<FindSalesChannelSliceResult> handle(FindSalesChannelSliceQuery query) {
        return findSalesChannelSliceUseCase.execute(query);
    }

    @Override
    public Class<FindSalesChannelSliceQuery> getQueryType() {
        return FindSalesChannelSliceQuery.class;
    }
}
