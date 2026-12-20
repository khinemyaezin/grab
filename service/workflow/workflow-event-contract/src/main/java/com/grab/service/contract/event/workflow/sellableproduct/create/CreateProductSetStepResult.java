package com.grab.service.contract.event.workflow.sellableproduct.create;

import com.grab.service.contract.event.workflow.sellableproduct.shared.ResolvedVariant;

import java.util.List;

public record CreateProductSetStepResult(
        String productId,
        List<ResolvedVariant> variants
) {}
