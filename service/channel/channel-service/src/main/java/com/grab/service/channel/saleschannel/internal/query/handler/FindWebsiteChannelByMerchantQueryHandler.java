package com.grab.service.channel.saleschannel.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.channel.saleschannel.internal.config.SalesChannelReadTransactional;
import com.saleschannel.application.model.read.FindWebsiteChannelByMerchantQuery;
import com.saleschannel.application.model.read.SalesChannelResult;
import com.saleschannel.application.port.inbound.FindWebsiteChannelByMerchantUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class FindWebsiteChannelByMerchantQueryHandler
        implements QueryHandler<FindWebsiteChannelByMerchantQuery, Optional<SalesChannelResult>> {

    private final FindWebsiteChannelByMerchantUseCase useCase;

    @Override
    @SalesChannelReadTransactional
    public Optional<SalesChannelResult> handle(FindWebsiteChannelByMerchantQuery query) {
        return useCase.execute(query);
    }

    @Override
    public Class<FindWebsiteChannelByMerchantQuery> getQueryType() {
        return FindWebsiteChannelByMerchantQuery.class;
    }
}
