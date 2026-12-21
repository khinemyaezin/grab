package com.region.application.model.read;

import com.grab.framework.cqrs.query.Query;

import java.util.Collection;
import java.util.List;

public record FindRegionsByIdsQuery(Collection<String> regionIds) implements Query<List<RegionResult>> {
}
