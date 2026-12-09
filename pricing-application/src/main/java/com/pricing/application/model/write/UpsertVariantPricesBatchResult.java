package com.pricing.application.model.write;

import java.math.BigDecimal;
import java.util.List;

public record UpsertVariantPricesBatchResult(
        List<AssignedPair> pairs,
        List<CompensationEntry> compensationEntries
) {

    public record AssignedPair(
            String variantId,
            String sku,
            String priceSetId
    ) {}

    public record CompensationEntry(
            String variantId,
            String sku,
            String priceSetId,
            boolean createdPriceSet,
            boolean createdBasePrice,
            String appliedPriceId,
            String previousPriceId,
            String previousTitle,
            String previousCurrencyCode,
            BigDecimal previousAmount,
            Integer previousMinQuantity,
            Integer previousMaxQuantity,
            List<PriceRuleInput> previousRules
    ) {}
}
