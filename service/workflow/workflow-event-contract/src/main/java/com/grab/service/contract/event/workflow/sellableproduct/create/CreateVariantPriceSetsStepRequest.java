package com.grab.service.contract.event.workflow.sellableproduct.create;

import com.grab.service.contract.event.workflow.sellableproduct.shared.PriceRuleInput;

import java.math.BigDecimal;
import java.util.List;

public record CreateVariantPriceSetsStepRequest(
        String merchantId,
        String productId,
        List<PricingAssignmentLine> lines
) {

    public record PricingAssignmentLine(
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
