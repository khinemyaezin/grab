package com.grab.service.contract.http.merchandising.inventory;

import java.util.List;

public record InventoryItemPageHttpResponse(
        List<InventoryItemHttpResponse> content,
        int page,
        int size,
        long totalElements
) {}
