package com.grab.service.contract.event.workflow.sellableproduct;

import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;

import java.util.ArrayList;
import java.util.List;

public final class SellableProductStepDescriptors {

    public static final String WORKFLOW_NAME = "create-sellable-product";
    public static final int WORKFLOW_VERSION = 1;
    public static final int PAYLOAD_VERSION = 1;

    public static final String OP_CREATE_PRODUCT_SET = "catalog.create-product-set";
    public static final String OP_DELETE_PRODUCT = "catalog.delete-product";
    public static final String OP_REPLACE_MEDIA = "catalog.replace-media";
    public static final String OP_REPLACE_DESCRIPTIONS = "catalog.replace-descriptions";
    public static final String OP_APPLY_STATUS = "catalog.apply-status";
    public static final String OP_CREATE_VARIANT_PRICE_SETS = "pricing.create-variant-price-sets";
    public static final String OP_DELETE_PRICE_SETS = "pricing.delete-price-sets";
    public static final String OP_CREATE_INVENTORY_ITEMS = "inventory.create-items";
    public static final String OP_DISCONTINUE_INVENTORY_ITEMS = "inventory.discontinue-items";
    public static final String OP_ASSERT_PUBLICATION_TARGETS = "saleschannel.assert-publication-targets";
    public static final String OP_ASSERT_PRODUCT_PUBLISHABLE = "catalog.assert-product-publishable";
    public static final String OP_ASSERT_STOCK_PATHS = "inventory.assert-stock-paths";
    public static final String OP_PUBLISH_TARGETS = "catalog.publish-targets";
    public static final String OP_UNPUBLISH_TARGETS = "catalog.unpublish-targets";

    public static final WorkflowStepDescriptor<CreateProductSetStepRequest, CreateProductSetStepResult, DeleteProductUndo> CREATE_PRODUCT_SET =
            WorkflowStepDescriptor.compensable(
                    OP_CREATE_PRODUCT_SET,
                    CreateProductSetStepRequest.class,
                    CreateProductSetStepResult.class,
                    OP_DELETE_PRODUCT,
                    DeleteProductUndo.class,
                    SellableProductStepDescriptors::toDeleteProductUndo
            );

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

    public static final WorkflowStepDescriptor<CreateVariantPriceSetsStepRequest, CreateVariantPriceSetsStepResult, DeletePriceSetsUndo> CREATE_VARIANT_PRICE_SETS =
            WorkflowStepDescriptor.compensable(
                    OP_CREATE_VARIANT_PRICE_SETS,
                    CreateVariantPriceSetsStepRequest.class,
                    CreateVariantPriceSetsStepResult.class,
                    OP_DELETE_PRICE_SETS,
                    DeletePriceSetsUndo.class,
                    SellableProductStepDescriptors::toDeletePriceSetsUndo
            );

    public static final WorkflowStepDescriptor<CreateInventoryItemsStepRequest, CreateInventoryItemsStepResult, DiscontinueInventoryUndo> CREATE_INVENTORY_ITEMS =
            WorkflowStepDescriptor.compensable(
                    OP_CREATE_INVENTORY_ITEMS,
                    CreateInventoryItemsStepRequest.class,
                    CreateInventoryItemsStepResult.class,
                    OP_DISCONTINUE_INVENTORY_ITEMS,
                    DiscontinueInventoryUndo.class,
                    SellableProductStepDescriptors::toDiscontinueInventoryUndo
            );

    public static final WorkflowStepDescriptor<ApplyStatusStepRequest, WorkflowUnit, Void> APPLY_STATUS =
            WorkflowStepDescriptor.subsumed(
                    OP_APPLY_STATUS,
                    ApplyStatusStepRequest.class,
                    WorkflowUnit.class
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
                    SellableProductStepDescriptors::toUnpublishTargetsUndo
            );

    private SellableProductStepDescriptors() {
    }

    private static DeleteProductUndo toDeleteProductUndo(
            CreateProductSetStepRequest request,
            CreateProductSetStepResult result
    ) {
        String merchantId = request.merchantId();
        String productId = result.productId();
        return new DeleteProductUndo(merchantId, productId);
    }

    private static DeletePriceSetsUndo toDeletePriceSetsUndo(
            CreateVariantPriceSetsStepRequest request,
            CreateVariantPriceSetsStepResult result
    ) {
        String merchantId = request.merchantId();
        List<CreateSellableProductResult.PricePair> pairs = result.pricePairs();
        List<String> priceSetIds = new ArrayList<>();
        if (pairs != null) {
            for (CreateSellableProductResult.PricePair pair : pairs) {
                priceSetIds.add(pair.priceSetId());
            }
        }
        List<String> immutableIds = List.copyOf(priceSetIds);
        return new DeletePriceSetsUndo(merchantId, immutableIds);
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

    private static UnpublishTargetsUndo toUnpublishTargetsUndo(
            PublishTargetsStepRequest request,
            PublishTargetsStepResult result
    ) {
        String merchantId = request.merchantId();
        String productId = request.productId();
        List<CreateSellableProductResult.PublishedTarget> published = result.publishedTargets();
        List<CreateSellableProductResult.PublishedTarget> targets = published == null
                ? List.of()
                : List.copyOf(published);
        return new UnpublishTargetsUndo(merchantId, productId, targets);
    }
}
