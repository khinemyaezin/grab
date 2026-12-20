package com.grab.service.contract.event.workflow.sellableproduct.update;

public record RestoreProductSnapshotUndo(
        String merchantId,
        String productId,
        String expectedCurrentName,
        String expectedCurrentCategoryId,
        String expectedCurrentSlug,
        ProductBeforeSnapshotPayload snapshot
) {}
