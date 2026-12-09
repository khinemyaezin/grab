package com.grab.service.contract.event.workflow.sellableproduct.shared;

import com.grab.service.contract.event.workflow.sellableproduct.create.ApplyStatusStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.create.DiscontinueInventoryUndo;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;

import java.util.List;

public final class SharedSellableProductStepDescriptors {

    public static final int WORKFLOW_VERSION = 1;
    public static final int PAYLOAD_VERSION = 1;

    public static final String OP_REPLACE_MEDIA = "catalog.replace-media";
    public static final String OP_REPLACE_DESCRIPTIONS = "catalog.replace-descriptions";
    public static final String OP_APPLY_STATUS = "catalog.apply-status";
    public static final String OP_CREATE_INVENTORY_ITEMS = "inventory.create-items";
    public static final String OP_DISCONTINUE_INVENTORY_ITEMS = "inventory.discontinue-items";
    public static final String OP_ADJUST_INVENTORY_ITEMS = "inventory.adjust-items";
    public static final String OP_UPSERT_VARIANT_PRICES = "pricing.upsert-variant-prices";
    public static final String OP_REVERT_VARIANT_PRICES = "pricing.revert-variant-prices";
    public static final String OP_SYNC_INVENTORY_ITEMS = "inventory.sync-items";
    public static final String OP_ASSERT_PUBLICATION_TARGETS = "saleschannel.assert-publication-targets";
    public static final String OP_ASSERT_PRODUCT_PUBLISHABLE = "catalog.assert-product-publishable";
    public static final String OP_ASSERT_STOCK_PATHS = "inventory.assert-stock-paths";
    public static final String OP_PUBLISH_TARGETS = "catalog.publish-targets";
    public static final String OP_UNPUBLISH_TARGETS = "catalog.unpublish-targets";

    public static final WorkflowStepDescriptor<ReplaceMediaStepRequest, WorkflowUnit, Void> REPLACE_MEDIA =
            WorkflowStepDescriptor.subsumed(
                    OP_REPLACE_MEDIA,
                    ReplaceMediaStepRequest.class,
                    WorkflowUnit.class
            );

    public static final WorkflowStepDescriptor<ReplaceDescriptionsStepRequest, WorkflowUnit, Void> REPLACE_DESCRIPTIONS =
            WorkflowStepDescriptor.subsumed(
                    OP_REPLACE_DESCRIPTIONS,
                    ReplaceDescriptionsStepRequest.class,
                    WorkflowUnit.class
            );

    public static final WorkflowStepDescriptor<ApplyStatusStepRequest, WorkflowUnit, Void> APPLY_STATUS =
            WorkflowStepDescriptor.subsumed(
                    OP_APPLY_STATUS,
                    ApplyStatusStepRequest.class,
                    WorkflowUnit.class
            );

    public static final WorkflowStepDescriptor<CreateInventoryItemsStepRequest, CreateInventoryItemsStepResult, DiscontinueInventoryUndo> CREATE_INVENTORY_ITEMS =
            WorkflowStepDescriptor.compensable(
                    OP_CREATE_INVENTORY_ITEMS,
                    CreateInventoryItemsStepRequest.class,
                    CreateInventoryItemsStepResult.class,
                    OP_DISCONTINUE_INVENTORY_ITEMS,
                    DiscontinueInventoryUndo.class,
                    SharedSellableProductStepDescriptors::toDiscontinueInventoryUndo
            );

    public static final WorkflowStepDescriptor<AdjustInventoryItemsStepRequest, AdjustInventoryItemsStepResult, Void> ADJUST_INVENTORY_ITEMS =
            WorkflowStepDescriptor.irreversible(
                    OP_ADJUST_INVENTORY_ITEMS,
                    AdjustInventoryItemsStepRequest.class,
                    AdjustInventoryItemsStepResult.class
            );

    public static final WorkflowStepDescriptor<UpsertVariantPricesStepRequest, UpsertVariantPricesStepResult, RevertVariantPricesUndo> UPSERT_VARIANT_PRICES =
            WorkflowStepDescriptor.compensable(
                    OP_UPSERT_VARIANT_PRICES,
                    UpsertVariantPricesStepRequest.class,
                    UpsertVariantPricesStepResult.class,
                    OP_REVERT_VARIANT_PRICES,
                    RevertVariantPricesUndo.class,
                    SharedSellableProductStepDescriptors::toRevertVariantPricesUndo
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

    private static DiscontinueInventoryUndo toDiscontinueInventoryUndo(
            CreateInventoryItemsStepRequest request,
            CreateInventoryItemsStepResult result
    ) {
        String merchantId = request.merchantId();
        String actorId = request.actorId();
        List<String> itemIds = result.inventoryItemIds();
        List<String> immutableIds = itemIds == null ? List.of() : List.copyOf(itemIds);
        return new DiscontinueInventoryUndo(merchantId, actorId, immutableIds);
    }

    private static RevertVariantPricesUndo toRevertVariantPricesUndo(
            UpsertVariantPricesStepRequest request,
            UpsertVariantPricesStepResult result
    ) {
        String merchantId = request.merchantId();
        List<UpsertVariantPricesStepResult.PriceCompensationEntry> rawEntries = result.compensationEntries();
        List<UpsertVariantPricesStepResult.PriceCompensationEntry> entries = rawEntries == null
                ? List.of()
                : List.copyOf(rawEntries);
        return new RevertVariantPricesUndo(merchantId, entries);
    }

    private static UnpublishTargetsUndo toUnpublishTargetsUndo(
            PublishTargetsStepRequest request,
            PublishTargetsStepResult result
    ) {
        String merchantId = request.merchantId();
        String productId = request.productId();
        List<PublishedTarget> newlyPublished = result.newlyPublishedTargets();
        List<PublishedTarget> sourceTargets = newlyPublished != null ? newlyPublished : result.publishedTargets();
        List<PublishedTarget> targets = sourceTargets == null
                ? List.of()
                : List.copyOf(sourceTargets);
        return new UnpublishTargetsUndo(merchantId, productId, targets);
    }
}
