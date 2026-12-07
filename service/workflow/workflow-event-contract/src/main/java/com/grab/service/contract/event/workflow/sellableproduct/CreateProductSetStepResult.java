package com.grab.service.contract.event.workflow.sellableproduct;

import java.util.List;

public record CreateProductSetStepResult(
        String productId,
        List<CreateSellableProductResult.ResolvedVariant> variants
) {}
