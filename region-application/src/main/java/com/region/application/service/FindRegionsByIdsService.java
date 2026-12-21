package com.region.application.service;

import com.region.application.model.read.FindRegionsByIdsQuery;
import com.region.application.model.read.RegionResult;
import com.region.application.model.read.RegionView;
import com.region.application.port.inbound.FindRegionsByIdsUseCase;
import com.region.application.port.outbound.RegionQueryPort;
import lombok.RequiredArgsConstructor;

import java.util.List;

@RequiredArgsConstructor
public class FindRegionsByIdsService implements FindRegionsByIdsUseCase {

    private final RegionQueryPort regionQueryPort;

    @Override
    public List<RegionResult> execute(FindRegionsByIdsQuery query) {
        if (query == null || query.regionIds() == null || query.regionIds().isEmpty()) {
            return List.of();
        }
        return regionQueryPort.findByIds(query.regionIds()).stream()
                .map(this::toResult)
                .toList();
    }

    private RegionResult toResult(RegionView view) {
        return new RegionResult(
                view.id(),
                view.name(),
                view.currencyCode(),
                view.status(),
                view.countryCodes()
        );
    }
}
