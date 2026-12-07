package com.grab.service.contract.event.workflow.sellableproduct;

import java.util.List;

public record AssertPublicationTargetsStepRequest(
        String merchantId,
        List<String> salesChannelIds
) {}
