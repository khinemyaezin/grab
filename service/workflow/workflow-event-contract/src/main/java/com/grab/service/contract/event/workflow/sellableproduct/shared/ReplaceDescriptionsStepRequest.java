package com.grab.service.contract.event.workflow.sellableproduct.shared;

import java.util.List;

public record ReplaceDescriptionsStepRequest(
        String merchantId,
        String productId,
        List<DescriptionInput> descriptions
) {}
