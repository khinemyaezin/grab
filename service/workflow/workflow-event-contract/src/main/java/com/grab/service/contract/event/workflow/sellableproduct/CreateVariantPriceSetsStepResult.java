package com.grab.service.contract.event.workflow.sellableproduct;

import java.util.List;

public record CreateVariantPriceSetsStepResult(
        List<CreateSellableProductResult.PricePair> pricePairs
) {}
