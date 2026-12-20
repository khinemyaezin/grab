package com.grab.service.contract.event.workflow.sellableproduct.shared;

public record PricePair(
        String variantId,
        String sku,
        String priceSetId
) {}
