package com.grab.service.contract.event.workflow.sellableproduct.shared;

import java.math.BigDecimal;
import java.util.List;

public record UpsertVariantPricesStepResult(
        List<PricePair> pricePairs,
        List<PriceCompensationEntry> compensationEntries
) {

    public UpsertVariantPricesStepResult(List<PricePair> pricePairs) {
        this(pricePairs, List.of());
    }

    public record PriceCompensationEntry(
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
