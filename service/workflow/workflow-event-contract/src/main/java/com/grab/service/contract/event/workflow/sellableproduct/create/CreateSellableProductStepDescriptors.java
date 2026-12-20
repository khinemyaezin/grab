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
    public static final String OP_REPLACE_MEDIA = SharedSellableProductStepDescriptors.OP_REPLACE_MEDIA;
    public static final String OP_REPLACE_DESCRIPTIONS = SharedSellableProductStepDescriptors.OP_REPLACE_DESCRIPTIONS;
    public static final String OP_APPLY_STATUS = SharedSellableProductStepDescriptors.OP_APPLY_STATUS;
    public static final String OP_CREATE_VARIANT_PRICE_SETS = "pricing.create-variant-price-sets";
    public static final String OP_DELETE_PRICE_SETS = "pricing.delete-price-sets";
    public static final String OP_CREATE_INVENTORY_ITEMS = SharedSellableProductStepDescriptors.OP_CREATE_INVENTORY_ITEMS;
    public static final String OP_DISCONTINUE_INVENTORY_ITEMS = SharedSellableProductStepDescriptors.OP_DISCONTINUE_INVENTORY_ITEMS;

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
            SharedSellableProductStepDescriptors.REPLACE_MEDIA;

    public static final WorkflowStepDescriptor<ReplaceDescriptionsStepRequest, WorkflowUnit, Void> REPLACE_DESCRIPTIONS =
            SharedSellableProductStepDescriptors.REPLACE_DESCRIPTIONS;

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
            SharedSellableProductStepDescriptors.CREATE_INVENTORY_ITEMS;

    public static final WorkflowStepDescriptor<ApplyStatusStepRequest, WorkflowUnit, Void> APPLY_STATUS =
            SharedSellableProductStepDescriptors.APPLY_STATUS;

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
}
