package com.grab.service.contract.event.workflow.sellableproduct.create;

import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishedTarget;
import com.grab.service.contract.event.workflow.sellableproduct.shared.ResolvedVariant;

import java.util.List;

public record CreateSellableProductResult(
        String productId,
        List<ResolvedVariant> variants,
        List<PricePair> pricePairs,
        List<String> inventoryItemIds,
        List<PublishedTarget> publishedTargets
) {}
