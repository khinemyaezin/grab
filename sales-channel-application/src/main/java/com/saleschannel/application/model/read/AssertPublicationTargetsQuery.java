package com.saleschannel.application.model.read;

import com.grab.framework.cqrs.query.Query;

import java.util.List;

public record AssertPublicationTargetsQuery(
        String merchantId,
        List<String> salesChannelIds,
        List<String> unpublishChannelIds
) implements Query<Void> {

    public AssertPublicationTargetsQuery(String merchantId, List<String> salesChannelIds) {
        this(merchantId, salesChannelIds, List.of());
    }
}
