package com.grab.service.contract.event.workflow.sellableproduct.shared;

import java.util.List;

public record UpsertVariantPricesStepResult(
        List<PricePair> pricePairs
) {}
