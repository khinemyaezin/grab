package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response;

import java.util.List;

public record BatchVariantImagesResponse(
        String productId,
        String variantId,
        List<String> mediaIds,
        String thumbnailMediaId
) {}
