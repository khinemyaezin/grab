package com.grab.service.contract.event.workflow.sellableproduct.create;

import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;

import java.util.List;

public record CreateVariantPriceSetsStepResult(
        List<PricePair> pricePairs
) {}
