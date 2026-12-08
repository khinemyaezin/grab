package com.grab.service.contract.event.workflow.sellableproduct.update;

import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishedTarget;
import com.grab.service.contract.event.workflow.sellableproduct.shared.ResolvedVariant;

import java.util.List;

public record UpdateSellableProductResult(
        String productId,
        List<ResolvedVariant> variants,
        List<PricePair> pricePairs,
        List<String> inventoryItemIds,
        List<PublishedTarget> publishedTargets
) {}
