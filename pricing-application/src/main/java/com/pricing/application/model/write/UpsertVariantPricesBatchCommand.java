package com.pricing.application.model.write;

import com.grab.framework.cqrs.command.Command;

import java.math.BigDecimal;
import java.util.List;

public record UpsertVariantPricesBatchCommand(
        String merchantId,
        String productId,
        List<Line> lines
) implements Command<UpsertVariantPricesBatchResult> {

    public record Line(
            String variantId,
            String sku,
            String title,
            String currencyCode,
            BigDecimal amount,
            Integer minQuantity,
            Integer maxQuantity,
            List<PriceRuleInput> rules
    ) {}
}
