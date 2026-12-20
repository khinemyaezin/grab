package com.pricing.application.model.write;

import com.grab.framework.cqrs.command.Command;

import java.math.BigDecimal;
import java.util.List;

public record RevertVariantPricesBatchCommand(
        String merchantId,
        List<Entry> entries
) implements Command<Void> {

    public record Entry(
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
