package com.grab.service.contract.event.workflow.sellableproduct.update;

import java.util.List;

public record FinalizeRemovedVariantsStepRequest(
        String merchantId,
        String productId,
        List<String> variantIds
) {}
