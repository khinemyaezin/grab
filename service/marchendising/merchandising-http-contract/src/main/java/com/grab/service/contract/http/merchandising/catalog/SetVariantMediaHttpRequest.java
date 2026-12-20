package com.grab.service.contract.http.merchandising.catalog;

import java.util.List;

public record SetVariantMediaHttpRequest(
        String merchantId,
        String productId,
        String variantId,
        List<String> mediaIds,
        String thumbnailMediaId
) {}
