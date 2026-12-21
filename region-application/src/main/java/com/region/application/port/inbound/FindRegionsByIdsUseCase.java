package com.region.application.port.inbound;

import com.region.application.model.read.FindRegionsByIdsQuery;
import com.region.application.model.read.RegionResult;

import java.util.List;

public interface FindRegionsByIdsUseCase {
    List<RegionResult> execute(FindRegionsByIdsQuery query);
}
