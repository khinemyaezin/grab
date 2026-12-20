package com.grab.service.contract.http.merchandising.catalog;

import java.util.List;

public record ProductMediaHttpResponse(
        String productId,
        List<Media> medias
) {
    public record Media(
            String id,
            String storageKey,
            String url,
            String contentType,
            int rank
    ) {}
}
