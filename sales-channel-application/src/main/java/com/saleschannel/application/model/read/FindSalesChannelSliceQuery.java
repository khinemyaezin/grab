package com.saleschannel.application.model.read;

import com.grab.framework.cqrs.query.Query;

import java.util.Optional;

public record FindSalesChannelSliceQuery(String salesChannelId)
        implements Query<Optional<FindSalesChannelSliceResult>> {
}
