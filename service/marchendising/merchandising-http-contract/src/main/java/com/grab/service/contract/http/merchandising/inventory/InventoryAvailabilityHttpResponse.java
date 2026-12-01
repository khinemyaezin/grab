package com.grab.service.contract.http.merchandising.inventory;

public record InventoryAvailabilityHttpResponse(
        int availableQty,
        boolean allowBackorder
) {}
