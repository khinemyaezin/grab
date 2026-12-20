package com.grab.service.channel.saleschannel.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.channel.saleschannel.internal.config.SalesChannelReadTransactional;
import com.saleschannel.application.model.read.AssertPublicationTargetsQuery;
import com.saleschannel.application.port.inbound.AssertPublicationTargetsUseCase;
import org.springframework.stereotype.Component;

@Component
public class AssertPublicationTargetsQueryHandler implements QueryHandler<AssertPublicationTargetsQuery, Void> {

    private final AssertPublicationTargetsUseCase assertPublicationTargetsUseCase;

    public AssertPublicationTargetsQueryHandler(AssertPublicationTargetsUseCase assertPublicationTargetsUseCase) {
        this.assertPublicationTargetsUseCase = assertPublicationTargetsUseCase;
    }

    @Override
    @SalesChannelReadTransactional
    public Void handle(AssertPublicationTargetsQuery query) {
        assertPublicationTargetsUseCase.execute(query);
        return null;
    }

    @Override
    public Class<AssertPublicationTargetsQuery> getQueryType() {
        return AssertPublicationTargetsQuery.class;
    }
}
