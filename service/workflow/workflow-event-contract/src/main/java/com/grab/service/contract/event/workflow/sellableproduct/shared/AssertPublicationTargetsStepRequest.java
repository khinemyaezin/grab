package com.grab.service.contract.event.workflow.sellableproduct.shared;

import java.util.List;

public record AssertPublicationTargetsStepRequest(
        String merchantId,
        List<String> salesChannelIds,
        List<String> unpublishChannelIds
) {

    public AssertPublicationTargetsStepRequest(String merchantId, List<String> salesChannelIds) {
        this(merchantId, salesChannelIds, List.of());
    }
}
