package com.grab.service.contract.event.workflow.sellableproduct.update;

import com.grab.service.contract.event.workflow.sellableproduct.shared.ResolvedVariant;

import java.util.List;

public record UpdateProductStepResult(
        String productId,
        String status,
        List<ResolvedVariant> variants
) {}
