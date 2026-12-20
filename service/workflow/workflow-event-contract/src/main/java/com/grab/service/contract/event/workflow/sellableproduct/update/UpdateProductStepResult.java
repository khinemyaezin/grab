package com.grab.service.contract.event.workflow.sellableproduct.update;

import com.grab.service.contract.event.workflow.sellableproduct.shared.ResolvedVariant;

import java.util.List;

public record UpdateProductStepResult(
        String productId,
        String status,
        List<ResolvedVariant> variants,
        String name,
        String categoryId,
        String slug,
        ProductBeforeSnapshotPayload beforeSnapshot,
        List<String> pendingRemovedVariantIds
) {

    public UpdateProductStepResult(
            String productId,
            String status,
            List<ResolvedVariant> variants
    ) {
        this(productId, status, variants, null, null, null, null, List.of());
    }
}
