package com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response;

import java.util.List;

public record ReplaceProductDescriptionsResponse(
        String productId,
        List<ProductResponse.Description> descriptions
) {}
