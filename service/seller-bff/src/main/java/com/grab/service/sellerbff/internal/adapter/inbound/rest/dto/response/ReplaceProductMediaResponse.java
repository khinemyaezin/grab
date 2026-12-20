package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response;

import java.util.List;

public record ReplaceProductMediaResponse(
        String productId,
        List<ProductResponse.Media> medias
) {}
