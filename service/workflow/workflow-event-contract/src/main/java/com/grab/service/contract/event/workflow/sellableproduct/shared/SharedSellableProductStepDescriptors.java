package com.grab.service.contract.event.workflow.sellableproduct.shared;

import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;

import java.util.List;

public final class SharedSellableProductStepDescriptors {

    public static final int WORKFLOW_VERSION = 1;
    public static final int PAYLOAD_VERSION = 1;

    public static final String OP_UPSERT_VARIANT_PRICES = "pricing.upsert-variant-prices";
    public static final String OP_SYNC_INVENTORY_ITEMS = "inventory.sync-items";
    public static final String OP_ASSERT_PUBLICATION_TARGETS = "saleschannel.assert-publication-targets";
    public static final String OP_ASSERT_PRODUCT_PUBLISHABLE = "catalog.assert-product-publishable";
    public static final String OP_ASSERT_STOCK_PATHS = "inventory.assert-stock-paths";
    public static final String OP_PUBLISH_TARGETS = "catalog.publish-targets";
    public static final String OP_UNPUBLISH_TARGETS = "catalog.unpublish-targets";

    public static final WorkflowStepDescriptor<UpsertVariantPricesStepRequest, UpsertVariantPricesStepResult, Void> UPSERT_VARIANT_PRICES =
            WorkflowStepDescriptor.irreversible(
                    OP_UPSERT_VARIANT_PRICES,
                    UpsertVariantPricesStepRequest.class,
                    UpsertVariantPricesStepResult.class
            );

    public static final WorkflowStepDescriptor<SyncInventoryItemsStepRequest, SyncInventoryItemsStepResult, Void> SYNC_INVENTORY_ITEMS =
            WorkflowStepDescriptor.irreversible(
                    OP_SYNC_INVENTORY_ITEMS,
                    SyncInventoryItemsStepRequest.class,
                    SyncInventoryItemsStepResult.class
            );

    public static final WorkflowStepDescriptor<AssertPublicationTargetsStepRequest, WorkflowUnit, Void> ASSERT_PUBLICATION_TARGETS =
            WorkflowStepDescriptor.assertion(
                    OP_ASSERT_PUBLICATION_TARGETS,
                    AssertPublicationTargetsStepRequest.class,
                    WorkflowUnit.class
            );

    public static final WorkflowStepDescriptor<AssertProductPublishableStepRequest, WorkflowUnit, Void> ASSERT_PRODUCT_PUBLISHABLE =
            WorkflowStepDescriptor.assertion(
                    OP_ASSERT_PRODUCT_PUBLISHABLE,
                    AssertProductPublishableStepRequest.class,
                    WorkflowUnit.class
            );

    public static final WorkflowStepDescriptor<AssertStockPathsStepRequest, WorkflowUnit, Void> ASSERT_STOCK_PATHS =
            WorkflowStepDescriptor.assertion(
                    OP_ASSERT_STOCK_PATHS,
                    AssertStockPathsStepRequest.class,
                    WorkflowUnit.class
            );

    public static final WorkflowStepDescriptor<PublishTargetsStepRequest, PublishTargetsStepResult, UnpublishTargetsUndo> PUBLISH_TARGETS =
            WorkflowStepDescriptor.compensable(
                    OP_PUBLISH_TARGETS,
                    PublishTargetsStepRequest.class,
                    PublishTargetsStepResult.class,
                    OP_UNPUBLISH_TARGETS,
                    UnpublishTargetsUndo.class,
                    SharedSellableProductStepDescriptors::toUnpublishTargetsUndo
            );

    private SharedSellableProductStepDescriptors() {
    }

    private static UnpublishTargetsUndo toUnpublishTargetsUndo(
            PublishTargetsStepRequest request,
            PublishTargetsStepResult result
    ) {
        String merchantId = request.merchantId();
        String productId = request.productId();
        List<PublishedTarget> published = result.publishedTargets();
        List<PublishedTarget> targets = published == null
                ? List.of()
                : List.copyOf(published);
        return new UnpublishTargetsUndo(merchantId, productId, targets);
    }
}
