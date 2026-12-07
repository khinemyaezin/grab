package com.grab.service.contract.event.workflow.sellableproduct;

import java.util.List;

public record AssertStockPathsStepRequest(
        String merchantId,
        List<String> salesChannelIds,
        List<String> trackedSkus
) {}
