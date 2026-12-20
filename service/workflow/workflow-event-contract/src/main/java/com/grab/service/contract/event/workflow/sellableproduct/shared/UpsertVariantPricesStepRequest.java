package com.grab.service.contract.event.workflow.sellableproduct.shared;

import java.math.BigDecimal;
import java.util.List;

public record UpsertVariantPricesStepRequest(
        String merchantId,
        String productId,
        List<PriceAssignmentLine> lines
) {
    public record PriceAssignmentLine(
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
