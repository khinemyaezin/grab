package com.grab.service.contract.event.workflow.sellableproduct;

import java.util.List;

public record ReplaceDescriptionsStepRequest(
        String merchantId,
        String productId,
        List<CreateSellableProductInput.DescriptionInput> descriptions
) {}
