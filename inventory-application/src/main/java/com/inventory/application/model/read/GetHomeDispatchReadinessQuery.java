package com.inventory.application.model.read;

import com.grab.framework.cqrs.query.Query;

import java.util.Optional;

public record GetHomeDispatchReadinessQuery(
        String merchantId,
        String websiteSalesChannelId
) implements Query<Optional<HomeDispatchReadinessResult>> {
}
