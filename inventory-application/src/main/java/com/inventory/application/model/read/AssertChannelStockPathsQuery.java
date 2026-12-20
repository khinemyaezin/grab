package com.inventory.application.model.read;

import com.grab.framework.cqrs.query.Query;

import java.util.List;

public record AssertChannelStockPathsQuery(
        String merchantId,
        List<String> salesChannelIds,
        List<String> trackedSkus
) implements Query<Void> {
}
