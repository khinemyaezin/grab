package com.grab.service.channel.region.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.channel.region.internal.config.RegionReadTransactional;
import com.region.application.model.read.FindRegionsByIdsQuery;
import com.region.application.model.read.RegionResult;
import com.region.application.port.inbound.FindRegionsByIdsUseCase;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class FindRegionsByIdsQueryHandler implements QueryHandler<FindRegionsByIdsQuery, List<RegionResult>> {

    private final FindRegionsByIdsUseCase useCase;

    public FindRegionsByIdsQueryHandler(FindRegionsByIdsUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    @RegionReadTransactional
    public List<RegionResult> handle(FindRegionsByIdsQuery query) {
        return useCase.execute(query);
    }

    @Override
    public Class<FindRegionsByIdsQuery> getQueryType() {
        return FindRegionsByIdsQuery.class;
    }
}
