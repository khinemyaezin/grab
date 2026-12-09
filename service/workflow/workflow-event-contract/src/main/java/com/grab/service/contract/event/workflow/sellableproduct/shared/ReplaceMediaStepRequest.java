package com.grab.service.contract.event.workflow.sellableproduct.shared;

import java.util.List;

public record ReplaceMediaStepRequest(
        String merchantId,
        String productId,
        List<MediaInput> medias
) {}
