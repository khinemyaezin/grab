package com.grab.service.contract.event.workflow.sellableproduct.create;

import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;
import com.grab.service.contract.event.workflow.sellableproduct.shared.ReplaceDescriptionsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.ReplaceMediaStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;

import java.util.ArrayList;
import java.util.List;

public final class CreateSellableProductStepDescriptors {

    public static final String WORKFLOW_NAME = "create-sellable-product";
    public static final int WORKFLOW_VERSION = SharedSellableProductStepDescriptors.WORKFLOW_VERSION;
    public static final int PAYLOAD_VERSION = SharedSellableProductStepDescriptors.PAYLOAD_VERSION;

    public static final String OP_CREATE_PRODUCT_SET = "catalog.create-product-set";
    public static final String OP_DELETE_PRODUCT = "catalog.delete-product";
    public static final String OP_REPLACE_MEDIA = "catalog.replace-media";
    public static final String OP_REPLACE_DESCRIPTIONS = "catalog.replace-descriptions";
    public static final String OP_APPLY_STATUS = "catalog.apply-status";
    public static final String OP_CREATE_VARIANT_PRICE_SETS = "pricing.create-variant-price-sets";
    public static final String OP_DELETE_PRICE_SETS = "pricing.delete-price-sets";
    public static final String OP_CREATE_INVENTORY_ITEMS = "inventory.create-items";
    public static final String OP_DISCONTINUE_INVENTORY_ITEMS = "inventory.discontinue-items";

    public static final WorkflowStepDescriptor<CreateProductSetStepRequest, CreateProductSetStepResult, DeleteProductUndo> CREATE_PRODUCT_SET =
            WorkflowStepDescriptor.compensable(
                    OP_CREATE_PRODUCT_SET,
                    CreateProductSetStepRequest.class,
                    CreateProductSetStepResult.class,
                    OP_DELETE_PRODUCT,
                    DeleteProductUndo.class,
                    CreateSellableProductStepDescriptors::toDeleteProductUndo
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
                    CreateSellableProductStepDescriptors::toDeletePriceSetsUndo
            );

    public static final WorkflowStepDescriptor<CreateInventoryItemsStepRequest, CreateInventoryItemsStepResult, DiscontinueInventoryUndo> CREATE_INVENTORY_ITEMS =
            WorkflowStepDescriptor.compensable(
                    OP_CREATE_INVENTORY_ITEMS,
                    CreateInventoryItemsStepRequest.class,
                    CreateInventoryItemsStepResult.class,
                    OP_DISCONTINUE_INVENTORY_ITEMS,
                    DiscontinueInventoryUndo.class,
                    CreateSellableProductStepDescriptors::toDiscontinueInventoryUndo
            );

    public static final WorkflowStepDescriptor<ApplyStatusStepRequest, WorkflowUnit, Void> APPLY_STATUS =
            WorkflowStepDescriptor.subsumed(
                    OP_APPLY_STATUS,
                    ApplyStatusStepRequest.class,
                    WorkflowUnit.class
            );

    private CreateSellableProductStepDescriptors() {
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
        List<PricePair> pairs = result.pricePairs();
        List<String> priceSetIds = new ArrayList<>();
        if (pairs != null) {
            for (PricePair pair : pairs) {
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
}
