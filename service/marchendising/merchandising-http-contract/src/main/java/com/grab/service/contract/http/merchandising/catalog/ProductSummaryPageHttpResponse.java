package com.grab.service.contract.http.merchandising.catalog;

import java.util.List;

public record ProductSummaryPageHttpResponse(
        List<ProductSummaryHttpResponse> content,
        int page,
        int size,
        long totalElements
) {}
