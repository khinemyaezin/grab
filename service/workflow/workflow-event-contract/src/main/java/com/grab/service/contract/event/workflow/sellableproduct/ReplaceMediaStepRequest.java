package com.grab.service.contract.event.workflow.sellableproduct;

import java.util.List;

public record ReplaceMediaStepRequest(
        String merchantId,
        String productId,
        List<CreateSellableProductInput.MediaInput> medias
) {}
