package com.grab.service.contract.http.merchandising.catalog;

import java.util.List;

public record ReplaceProductMediaHttpRequest(
        String merchantId,
        String productId,
        List<Media> medias
) {
    public record Media(
            String id,
            String storageKey,
            String contentType,
            Integer rank
    ) {}
}
