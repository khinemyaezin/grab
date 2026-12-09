package com.grab.service.contract.event.workflow.sellableproduct.create;

import java.util.List;

public record CreateProductSetStepRequest(
        String merchantId,
        CreateSellableProductInput.ProductInput product,
        List<CreateSellableProductInput.VariantTypeInput> variantTypes
) {}
